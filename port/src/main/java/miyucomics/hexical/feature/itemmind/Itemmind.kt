package miyucomics.hexical.feature.itemmind

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.PackagedItemCastEnv
import at.petrak.hexcasting.api.casting.eval.vm.LegacyContinuationNbt
import at.petrak.hexcasting.api.casting.iota.GarbageIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.mishaps.MishapOthersName
import at.petrak.hexcasting.api.utils.TreeList
import miyucomics.hexical.HexicalMain
import miyucomics.hexical.feature.charming.Charm
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.NbtOps
import net.minecraft.resources.RegistryOps
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister

internal object Itemmind {
    private const val KEY = "itemmind"
    private val components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, HexicalMain.MOD_ID)
    private val memory = components.register(KEY) { ->
        DataComponentType.builder<Iota>().persistent(IotaType.TYPED_CODEC)
            .networkSynchronized(IotaType.TYPED_STREAM_CODEC).build()
    }

    fun register(bus: IEventBus) = components.register(bus)

    private fun carrier(env: CastingEnvironment): ItemStack = (
        if (env is PackagedItemCastEnv) {
            (env.castingEntity as? ServerPlayer)?.getItemInHand(env.castingHand)
        } else Charm.castingStack(env)
    )?.takeUnless(ItemStack::isEmpty) ?: throw NeedsItem()

    private fun legacy(stack: ItemStack, env: CastingEnvironment): Iota? {
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getCompound(KEY)?.orElse(null) ?: return null
        val nativeTag = try {
            if (tag.contains("hexcasting:type") && tag.getStringOr("hexcasting:type", "") != "hexcasting:continuation") {
                LegacyContinuationNbt.iotas(ListTag().also { it.add(tag) })[0]
            } else tag
        } catch (_: IllegalArgumentException) {
            return null
        }
        return IotaType.TYPED_CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, env.world.registryAccess()), nativeTag)
            .result().orElse(null)?.takeUnless { it is GarbageIota }
    }

    val read = object : ConstMediaAction {
        override val argc = 0

        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val stack = carrier(env)
            return listOf(stack.get(memory.get()) ?: legacy(stack, env) ?: NullIota())
        }
    }

    val write = object : SpellAction {
        override val argc = 1

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val stack = carrier(env)
            val value = args[0]
            if (IotaType.isTooLargeToSerialize(listOf(value))) throw MishapInvalidIota.of(value, 0, "itemmind_iota")
            val caster = env.castingEntity as? ServerPlayer
            MishapOthersName.getTrueNameMishapFromDatum(env.world, value, caster)?.let { throw it }
            val spell = object : RenderedSpell {
                override fun cast(env: CastingEnvironment) {
                    if (carrier(env) !== stack) return
                    stack.set(memory.get(), value)
                    val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return
                    if (!tag.contains(KEY)) return
                    tag.remove(KEY)
                    if (tag.isEmpty) stack.remove(DataComponents.CUSTOM_DATA)
                    else CustomData.set(DataComponents.CUSTOM_DATA, stack, tag)
                }
            }
            return SpellAction.Result(spell, 0L, listOf())
        }
    }

    private class NeedsItem : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(DyeColor.RED)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context) = error("hexical:needs_item_bound")
        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>) = stack
    }
}
