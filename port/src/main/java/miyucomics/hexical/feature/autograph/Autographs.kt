package miyucomics.hexical.feature.autograph

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv
import at.petrak.hexcasting.api.casting.getPlayer
import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.casting.mishaps.MishapBadOffhandItem
import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.api.utils.TreeList
import com.mojang.serialization.Dynamic
import miyucomics.hexical.HexicalMain
import net.minecraft.SharedConstants
import net.minecraft.core.HolderLookup
import net.minecraft.core.UUIDUtil
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.resources.RegistryOps
import net.minecraft.server.level.ServerPlayer
import net.minecraft.util.datafix.DataFixers
import net.minecraft.util.datafix.fixes.References
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import ram.talia.moreiotas.api.getItemStack

object Autographs {
    private const val LEGACY_TAG = "autographs"
    private const val ORIGINAL_DATA_VERSION = 3465
    private val components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, HexicalMain.MOD_ID)
    private val codec = Autograph.CODEC.listOf()
    private val signatures = components.register(LEGACY_TAG) { ->
        DataComponentType.builder<List<Autograph>>()
            .persistent(codec).networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(codec)).build()
    }

    fun register(bus: IEventBus) = components.register(bus)

    private fun native(stack: ItemStack): List<Autograph> = stack.getOrDefault(signatures.get(), emptyList())

    private fun legacy(stack: ItemStack) =
        stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getListOrEmpty(LEGACY_TAG)

    @JvmStatic
    fun read(stack: ItemStack, registries: HolderLookup.Provider?): List<Autograph> {
        val older = if (registries == null) emptyList() else legacy(stack).mapNotNull {
            decode(it as? CompoundTag, registries)
        }
        return (native(stack) + older).distinctBy(Autograph::name)
    }

    private fun decode(entry: CompoundTag?, registries: HolderLookup.Provider): Autograph? {
        val name = entry?.getStringOr("name", "")?.takeIf(String::isNotEmpty) ?: return null
        val saved = entry.getCompound("pigment").orElse(null) ?: return null
        if (saved.isEmpty) return Autograph(name, FrozenPigment.DEFAULT.get())
        val owner = saved.read("owner", UUIDUtil.CODEC).orElse(null) ?: return null
        val stack = saved.getCompound("stack").orElse(null) ?: return null
        val fixed = if (stack.contains("Count")) {
            DataFixers.getDataFixer().update(References.ITEM_STACK, Dynamic(NbtOps.INSTANCE, stack),
                ORIGINAL_DATA_VERSION, SharedConstants.getCurrentVersion().dataVersion().version()).value
        } else stack
        val pigment = ItemStack.CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, registries), fixed)
            .result().orElse(null) ?: return null
        return Autograph(name, FrozenPigment(pigment, owner))
    }

    @JvmStatic
    fun erase(stack: ItemStack) {
        stack.remove(signatures.get())
        removeLegacy(stack)
    }

    private fun removeLegacy(stack: ItemStack) {
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return
        if (!tag.contains(LEGACY_TAG)) return
        tag.remove(LEGACY_TAG)
        if (tag.isEmpty) stack.remove(DataComponents.CUSTOM_DATA)
        else CustomData.set(DataComponents.CUSTOM_DATA, stack, tag)
    }

    val sign = object : SpellAction {
        override val argc = 0

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            if (env !is StaffCastEnv) throw NeedsStaff()
            val held = env.getHeldItemToOperateOn { !it.isEmpty } ?: throw MishapBadOffhandItem.of(null, "anything")
            val player = env.castingEntity as? ServerPlayer ?: throw NeedsStaff()
            val stack = held.stack()
            val older = legacy(stack)
            val decoded = older.mapNotNull { decode(it as? CompoundTag, env.world.registryAccess()) }
            val pigment = env.pigment
            val signer = Autograph(player.gameProfile.name, FrozenPigment(pigment.item.copy(), pigment.owner))
            val existing = (native(stack) + decoded).distinctBy(Autograph::name)
            val signed = listOf(signer) + existing.filterNot { it.name == signer.name }
            val spell = object : RenderedSpell {
                override fun cast(env: CastingEnvironment) {
                    if (env.getHeldItemToOperateOn { !it.isEmpty }?.stack() !== stack) return
                    stack.set(signatures.get(), signed)
                    if (older.size == decoded.size) removeLegacy(stack)
                }
            }
            return SpellAction.Result(spell, 0L, listOf())
        }
    }

    val verify = object : ConstMediaAction {
        override val argc = 2

        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val stack = args.getItemStack(0, argc)
            val current = native(stack)
            val older = legacy(stack)
            if (current.isEmpty() && older.isEmpty()) return listOf(BooleanIota(false))
            val playerName = args.getPlayer(env.world, 1, argc).gameProfile.name
            return listOf(BooleanIota(current.any { it.name == playerName }
                || older.any { (it as? CompoundTag)?.getStringOr("name", "") == playerName }))
        }
    }

    private class NeedsStaff : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(DyeColor.RED)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context) = error("hexical:needs_staff")
        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>) = stack
    }
}
