package miyucomics.hexical.feature.charming

import at.petrak.hexcasting.api.HexAPI
import at.petrak.hexcasting.api.addldata.ADIotaHolder
import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.ExecutionClientView
import at.petrak.hexcasting.api.casting.eval.env.PlayerBasedCastEnv
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM
import at.petrak.hexcasting.api.casting.getItemEntity
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.getPositiveDouble
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.casting.mishaps.MishapBadEntity
import at.petrak.hexcasting.api.casting.mishaps.MishapBadOffhandItem
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.mishaps.MishapOthersName
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.utils.TreeList
import com.mojang.serialization.Codec
import com.mojang.serialization.DataResult
import com.mojang.serialization.codecs.RecordCodecBuilder
import miyucomics.hexical.HexicalMain
import miyucomics.hexical.feature.curio.CurioItem
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.registries.Registries
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.ItemStack
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister

object Charm {
    private val components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, HexicalMain.MOD_ID)
    private val state = components.register("charmed") { ->
        DataComponentType.builder<State>().persistent(State.CODEC)
            .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(State.CODEC)).build()
    }

    internal fun register(bus: IEventBus) {
        components.register(bus)
        bus.addListener(CharmUse::register)
    }

    @JvmStatic
    fun accepts(stack: ItemStack, button: Int, sneaking: Boolean): Boolean {
        val charm = stack.get(state.get()) ?: return false
        return button in 0..7 && button in if (sneaking) charm.sneakInputs else charm.normalInputs
    }

    @JvmStatic fun media(stack: ItemStack): Long? = stack.get(state.get())?.media
    internal fun program(stack: ItemStack): List<Iota>? = stack.get(state.get())?.program

    @JvmStatic fun capacity(stack: ItemStack): Long? = stack.get(state.get())?.capacity

    @JvmStatic
    fun activate(player: ServerPlayer, hand: InteractionHand, button: Int): ExecutionClientView? {
        if (!player.isAlive || player.isSpectator || button !in 0..7) return null
        val stack = player.getItemInHand(hand)
        if (!accepts(stack, button, player.isShiftKeyDown)) return null
        if (hand == InteractionHand.OFF_HAND && accepts(player.mainHandItem, button, player.isShiftKeyDown)) return null
        val charm = stack.get(state.get()) ?: return null
        val vm = CastingVM(CastingImage().copy(stack = TreeList.from(listOf(DoubleIota(button.toDouble())))),
            CharmCastEnv(player, hand, stack))
        val curio = stack.item as? CurioItem
        val result = vm.queueExecuteAndWrapIotas(charm.program, player.level())
        if (!stack.isEmpty) curio?.onCharmCast(player, stack, hand, vm.image.stack)
        return result
    }

    internal fun castingStack(env: CastingEnvironment): ItemStack? = (env as? CharmCastEnv)?.stack

    private fun removeCharm(stack: ItemStack) {
        stack.remove(state.get())
        if (stack.item is CurioItem) stack.shrink(1)
    }

    private fun assertNoTrueName(value: Iota, env: CastingEnvironment) {
        val mishap = MishapOthersName.getTrueNameMishapFromDatum(env.world, value, env.castingEntity as? ServerPlayer)
        if (mishap != null) throw mishap
    }

    private fun buttons(args: List<Iota>, index: Int): List<Int> =
        args.getList(index, 4).map {
            (it as? DoubleIota)?.double?.toInt() ?: throw MishapInvalidIota.of(args[index], 3 - index, "number_list")
        }

    internal val apply: SpellAction = object : SpellAction {
        override val argc = 4

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val stack = env.getHeldItemToOperateOn { !it.isEmpty && !it.has(state.get()) }?.stack()
                ?: throw MishapBadOffhandItem.of(null, "uncharmed")
            val program = args.getList(0, argc).toList()
            assertNoTrueName(args[0], env)
            val reserve = args.getPositiveDouble(1, argc)
            val maximum = (Long.MAX_VALUE / stack.count - 3 * MediaConstants.CRYSTAL_UNIT) / MediaConstants.DUST_UNIT
            if (reserve > maximum) throw MishapInvalidIota.of(args[1], 2, "charmed_item")
            if (IotaType.isTooLargeToSerialize(program)) throw MishapInvalidIota.ofType(args[0], 3, "list")
            val capacity = (reserve * MediaConstants.DUST_UNIT).toLong()
            val price = (3 * MediaConstants.CRYSTAL_UNIT + MediaConstants.DUST_UNIT.toLong() * reserve.toLong()) * stack.count
            return SpellAction.Result(Change(stack, State(capacity, capacity, program, buttons(args, 2), buttons(args, 3))),
                price, emptyList())
        }
    }

    internal val remove: SpellAction = object : SpellAction {
        override val argc = 1

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val entity = args.getItemEntity(env.world, 0, argc)
            env.assertEntityInRange(entity)
            val stack = entity.item
            if (!stack.has(state.get())) throw MishapBadEntity.of(entity, "charmed_item")
            return SpellAction.Result(Discharm(entity), MediaConstants.DUST_UNIT,
                listOf(ParticleSpray.burst(entity.position(), 1.0)))
        }
    }

    private fun holder(env: CastingEnvironment, write: Boolean): ADIotaHolder {
        val charm = env as? CharmCastEnv ?: throw NeedsCharmedItem()
        return HexAPI.instance().findIotaHolder(charm.stack)
            ?: throw MishapBadOffhandItem.of(charm.stack, if (write) "iota.write" else "iota.read")
    }

    internal fun read(env: CastingEnvironment): List<Iota> = listOf(holder(env, false).readIota() ?: NullIota())

    internal val write: SpellAction = object : SpellAction {
        override val argc = 1

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val holder = holder(env, true)
            val value = args[0]
            if (!holder.writeIota(value, true)) {
                throw MishapBadOffhandItem.of((env as CharmCastEnv).stack, "iota.readonly", value.display())
            }
            assertNoTrueName(value, env)
            return SpellAction.Result(Write(holder, value), 0, emptyList())
        }
    }

    private class CharmCastEnv(caster: ServerPlayer, hand: InteractionHand, val stack: ItemStack) :
        PlayerBasedCastEnv(caster, hand) {
        override fun getCastingHand() = castingHand
        override fun getPigment() = HexAPI.instance().getPigment(caster)

        override fun extractMediaEnvironment(cost: Long, simulate: Boolean): Long {
            if (caster.isCreative) return 0
            if (cost <= 0) return cost
            val charm = stack.get(state.get()) ?: return cost
            val debit = minOf(charm.media, cost)
            if (!simulate) {
                if (debit == charm.media) removeCharm(stack)
                else stack.set(state.get(), charm.copy(media = charm.media - debit))
            }
            return cost - debit
        }
    }

    private data class State(val media: Long, val capacity: Long, val program: List<Iota>,
                             val normalInputs: List<Int>, val sneakInputs: List<Int>) {
        companion object {
            val CODEC: Codec<State> = RecordCodecBuilder.create { builder ->
                builder.group(
                    Codec.LONG.fieldOf("media").forGetter(State::media),
                    Codec.LONG.fieldOf("capacity").forGetter(State::capacity),
                    IotaType.TYPED_CODEC.listOf().fieldOf("program").forGetter(State::program),
                    Codec.INT.listOf().fieldOf("normal_inputs").forGetter(State::normalInputs),
                    Codec.INT.listOf().fieldOf("sneak_inputs").forGetter(State::sneakInputs)
                ).apply(builder, ::State)
            }.validate { charm ->
                if (charm.media in 0..charm.capacity) DataResult.success(charm)
                else DataResult.error { "Invalid charm media balance" }
            }
        }
    }

    private data class Discharm(val entity: ItemEntity) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val stack = entity.item.copy()
            removeCharm(stack)
            if (stack.isEmpty) entity.discard() else entity.item = stack
        }
    }

    private data class Change(val stack: ItemStack, val charm: State) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            stack.set(state.get(), charm)
        }
    }

    private data class Write(val holder: ADIotaHolder, val value: Iota) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            holder.writeIota(value, false)
        }
    }

    private class NeedsCharmedItem : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(DyeColor.RED)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context) = error("hexical:needs_charmed_item")
        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>) = stack
    }
}
