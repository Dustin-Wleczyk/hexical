package miyucomics.hexical.feature.wristpocket

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.CircleCastEnv
import at.petrak.hexcasting.api.casting.eval.env.PlayerBasedCastEnv
import at.petrak.hexcasting.api.casting.getItemEntity
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.utils.TreeList
import com.mojang.serialization.Dynamic
import miyucomics.hexical.HexicalMain
import miyucomics.hexical.feature.pedestal.AbsorbArm
import net.minecraft.SharedConstants
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import net.minecraft.resources.RegistryOps
import net.minecraft.server.level.ServerPlayer
import net.minecraft.util.datafix.DataFixers
import net.minecraft.util.datafix.fixes.References
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.ItemStack
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.attachment.AttachmentType
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.registries.NeoForgeRegistries
import ram.talia.moreiotas.api.casting.iota.ItemStackIota
import java.util.function.Supplier

internal object Wristpocket {
    private val attachments = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, HexicalMain.MOD_ID)
    private val pocket = attachments.register("wristpocket") { ->
        AttachmentType.builder(Supplier { ItemStack.EMPTY })
            .serialize(ItemStack.OPTIONAL_CODEC.fieldOf("stack")) { !it.isEmpty }
            .copyOnDeath()
            .build()
    }

    fun register(bus: IEventBus) = attachments.register(bus)

    fun stored(player: ServerPlayer): ItemStack = player.getData(pocket)

    fun clear(player: ServerPlayer) {
        set(player, ItemStack.EMPTY)
    }

    /** Reads the original 1.20.1 top-level player stack. A native attachment is authoritative. */
    fun importLegacy(player: ServerPlayer, original: CompoundTag): Boolean {
        if (player.hasData(pocket)) return true
        if (original.isEmpty || original.getIntOr("Count", 1) == 0) return true

        val data = try {
            DataFixers.getDataFixer().update(References.ITEM_STACK, Dynamic(NbtOps.INSTANCE, original),
                3465, SharedConstants.getCurrentVersion().dataVersion().version()).value
        } catch (_: RuntimeException) {
            return false
        }
        val ops = RegistryOps.create(NbtOps.INSTANCE, player.level().registryAccess())
        val stack = ItemStack.CODEC.parse(ops, data).result().orElse(null) ?: return false
        if (stack.isEmpty) return false
        set(player, stack)
        return true
    }

    private fun set(player: ServerPlayer, stack: ItemStack) {
        if (stack.isEmpty) player.removeData(pocket) else player.setData(pocket, stack)
    }

    private data class PocketSlot(val identity: Any, val read: () -> ItemStack, val write: (ItemStack) -> Unit)

    private fun slot(env: CastingEnvironment): PocketSlot? = when (env) {
        is PlayerBasedCastEnv -> (env.castingEntity as? ServerPlayer)?.let { player ->
            PocketSlot(player, { stored(player) }, { set(player, it) })
        }
        is CircleCastEnv -> AbsorbArm.bound(env)?.let { pedestal ->
            PocketSlot(pedestal, pedestal::held, { pedestal.setItem(0, it) })
        }
        else -> null
    }

    fun inspect(env: CastingEnvironment): List<Iota> =
        listOf(ItemStackIota.createFiltered((slot(env) ?: throw NeedsWristpocket()).read()))

    val exchange: SpellAction = object : SpellAction {
        override val argc = 0

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val caster = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()
            return SpellAction.Result(Exchange(caster, env.otherHand), MediaConstants.DUST_UNIT / 8, emptyList())
        }
    }

    private data class Exchange(val player: ServerPlayer, val hand: InteractionHand) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val pocket = stored(player)
            set(player, player.getItemInHand(hand))
            player.setItemInHand(hand, pocket)
        }
    }

    val sleight: SpellAction = object : SpellAction {
        override val argc = 1

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val pocket = slot(env) ?: throw NeedsWristpocket()
            val (effect, pos) = when (args[0]) {
                is EntityIota -> {
                    val item = args.getItemEntity(env.world, 0, argc)
                    env.assertEntityInRange(item)
                    Swap(pocket, item) to item.position()
                }
                is Vec3Iota -> {
                    val pos = args.getVec3(0, argc)
                    env.assertVecInRange(pos)
                    Conjure(pocket, pos) to pos
                }
                else -> throw MishapInvalidIota.of(args[0], 0, "entity_or_vector")
            }
            return SpellAction.Result(effect, MediaConstants.DUST_UNIT / 4, listOf(ParticleSpray.burst(pos, 1.0)))
        }
    }

    private data class Conjure(val pocket: PocketSlot, val pos: Vec3) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            if (slot(env)?.identity !== pocket.identity) return
            val stack = pocket.read()
            if (!stack.isEmpty && env.world.addFreshEntity(ItemEntity(env.world, pos.x, pos.y, pos.z, stack))) {
                pocket.write(ItemStack.EMPTY)
            }
        }
    }

    private data class Swap(val pocket: PocketSlot, val item: ItemEntity) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            if (item.isRemoved || slot(env)?.identity !== pocket.identity) return
            val stack = pocket.read()
            if (stack === item.item) return
            pocket.write(item.item)
            if (stack.isEmpty) item.discard() else item.item = stack
        }
    }

    private class NeedsWristpocket : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(DyeColor.RED)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context) = error("hexical:needs_wristpocket")
        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>): TreeList<Iota> {
            env.mishapEnvironment.dropHeldItems()
            return stack
        }
    }
}
