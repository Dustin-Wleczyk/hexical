package miyucomics.hexical.feature.genie_lamp

import at.petrak.hexcasting.api.HexAPI
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.PlayerBasedCastEnv
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM
import at.petrak.hexcasting.api.casting.eval.vm.LegacyContinuationNbt
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.getPositiveDouble
import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.casting.mishaps.MishapBadOffhandItem
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.mishaps.MishapOthersName
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.utils.TreeList
import at.petrak.hexcasting.common.items.magic.ItemMediaHolder
import at.petrak.hexcasting.common.lib.HexDataComponents
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import miyucomics.hexical.HexicalMain
import miyucomics.hexical.misc.HexicalTrigger
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.NbtOps
import net.minecraft.resources.RegistryOps
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundSource
import net.minecraft.util.RandomSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.Rarity
import net.minecraft.world.item.trading.ItemCost
import net.minecraft.world.item.trading.MerchantOffer
import net.minecraft.world.item.trading.MerchantOffers
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister

object GenieLamps {
    internal const val LIMIT = 100_000 * MediaConstants.DUST_UNIT

    private val items = DeferredRegister.createItems(HexicalMain.MOD_ID)
    private val sounds = DeferredRegister.create(Registries.SOUND_EVENT, HexicalMain.MOD_ID)
    private val components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, HexicalMain.MOD_ID)
    private val criteria = DeferredRegister.create(Registries.TRIGGER_TYPE, HexicalMain.MOD_ID)

    private val handLamp = items.registerItem("hand_lamp") { LampItem(it.rarity(Rarity.RARE), false) }
    private val archLamp = items.registerItem("arch_lamp") { LampItem(it.rarity(Rarity.EPIC), true) }
    private val activate = sounds.register("lamp_activate", SoundEvent::createVariableRangeEvent)
    private val deactivate = sounds.register("lamp_deactivate", SoundEvent::createVariableRangeEvent)
    private val wished = criteria.register("wish") { -> HexicalTrigger() }
    internal val session = components.register("lamp_session") { ->
        DataComponentType.builder<Session>().persistent(Session.CODEC).build()
    }

    fun register(bus: IEventBus) {
        items.register(bus)
        sounds.register(bus)
        components.register(bus)
        criteria.register(bus)
    }

    @JvmStatic
    fun appendOffers(offers: MerchantOffers, random: RandomSource) {
        if (random.nextFloat() < 0.4f) offers.add(lampOffer(handLamp.get(), 32, random))
        if (random.nextFloat() < 0.1f) offers.add(lampOffer(archLamp.get(), 64, random))
    }

    private fun lampOffer(item: LampItem, price: Int, random: RandomSource): MerchantOffer {
        val dust = MediaConstants.DUST_UNIT
        val reserve = (random.nextDouble() * 160 * dust).toLong()
        return MerchantOffer(ItemCost(Items.EMERALD, price), ItemMediaHolder.withMedia(ItemStack(item), reserve, 320 * dust), 1, 1, 1f)
    }

    internal fun program(stack: ItemStack, level: ServerLevel): List<Iota>? {
        stack.get(HexDataComponents.HEX_HOLDER_PATTERNS.get())?.let { return it }
        val old = stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getList("hex")?.orElse(null) ?: return null
        return try {
            val converted = LegacyContinuationNbt.iotas(old)
            IotaType.TYPED_CODEC.listOf().parse(RegistryOps.create(NbtOps.INSTANCE, level.registryAccess()), converted)
                .result().orElse(null)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    internal fun hasProgram(stack: ItemStack): Boolean =
        stack.has(HexDataComponents.HEX_HOLDER_PATTERNS.get())
            || stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getList("hex")?.isPresent == true

    internal fun start(stack: ItemStack, player: ServerPlayer) {
        stack.set(session.get(), Session(player.eyePosition, player.lookAngle, player.deltaMovement, player.level().gameTime, NullIota()))
        sound(player, true)
    }

    internal fun stop(stack: ItemStack, player: ServerPlayer, hand: InteractionHand) {
        val last = stack.remove(session.get()) ?: return
        play(stack, player, hand, last, true)
        sound(player, false)
    }

    internal fun tick(stack: ItemStack, player: ServerPlayer, hand: InteractionHand) {
        val lamp = stack.item as? LampItem ?: return
        if (!player.isAlive || player.isSpectator || lamp.getMedia(stack) <= 0) return
        val current = stack.get(session.get()) ?: return
        play(stack, player, hand, current, false)
    }

    private fun sound(player: ServerPlayer, starting: Boolean) {
        player.level().playSound(null, player, if (starting) activate.get() else deactivate.get(), SoundSource.MASTER, 1f, 1f)
    }

    private fun play(stack: ItemStack, player: ServerPlayer, hand: InteractionHand, data: Session, finale: Boolean) {
        if (!player.isAlive || player.isSpectator) return
        val level = player.level()
        val instructions = program(stack, level) ?: return
        CastingVM(CastingImage(), LampEnvironment(player, hand, stack, data, finale)).queueExecuteAndWrapIotas(instructions, level)
    }

    val wish = object : SpellAction {
        override val argc = 2

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val stack = env.getHeldItemToOperateOn { it.item is LampItem }?.stack()
                ?: throw MishapBadOffhandItem.of(null, "lamp")
            val program = args.getList(0, argc).toList()
            checkNames(env, args[0])
            if (IotaType.isTooLargeToSerialize(program)) throw MishapInvalidIota.ofType(args[0], 1, "list")
            val requested = (args.getPositiveDouble(1, argc) * MediaConstants.DUST_UNIT).toLong()
            val lamp = stack.item as LampItem
            val balance = lamp.getMedia(stack)
            val deposit = minOf(LIMIT - balance, requested)
            val spent = object : RenderedSpell {
                override fun cast(env: CastingEnvironment) {
                    stack.set(HexDataComponents.HEX_HOLDER_PATTERNS.get(), program)
                    ItemMediaHolder.withMedia(stack, balance + deposit, balance + deposit)
                    (env.castingEntity as? ServerPlayer)?.let { wished.get().trigger(it) }
                }
            }
            return SpellAction.Result(spent, deposit, emptyList())
        }
    }

    val position = read { Vec3Iota(it.data.position) }
    val rotation = read { Vec3Iota(it.data.look) }
    val velocity = read { Vec3Iota(it.data.velocity) }
    val elapsed = read { DoubleIota((it.world.gameTime - it.data.started - 1).toDouble()) }
    val media = read { DoubleIota(((it.stack.item as LampItem).getMedia(it.stack) / MediaConstants.DUST_UNIT).toDouble()) }
    val storage = read { it.data.storage }
    val finale = read { BooleanIota(it.finale) }

    val store = object : SpellAction {
        override val argc = 1

        override fun hasCastingSound(env: CastingEnvironment) = false
        override fun awardsCastingStat(env: CastingEnvironment) = false

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val lamp = env as? LampEnvironment ?: throw NeedsLamp()
            val value = args[0]
            if (lamp.stack.item === archLamp.get()) checkNames(env, value)
            if (IotaType.isTooLargeToSerialize(listOf(value))) throw MishapInvalidIota.ofType(value, 0, "list")
            return SpellAction.Result(object : RenderedSpell {
                override fun cast(env: CastingEnvironment) = lamp.remember(value)
            }, 0, emptyList())
        }
    }

    private fun checkNames(env: CastingEnvironment, value: Iota) {
        val mishap = MishapOthersName.getTrueNameMishapFromDatum(env.world, value, env.castingEntity as? ServerPlayer)
        if (mishap != null) throw mishap
    }

    private fun read(get: (LampEnvironment) -> Iota): ConstMediaAction = object : ConstMediaAction {
        override val argc = 0
        override fun execute(args: List<Iota>, env: CastingEnvironment) =
            listOf(get(env as? LampEnvironment ?: throw NeedsLamp()))
    }

    internal data class Session(val position: Vec3, val look: Vec3, val velocity: Vec3, val started: Long, val storage: Iota) {
        companion object {
            val CODEC: Codec<Session> = RecordCodecBuilder.create { builder ->
                builder.group(
                    Vec3.CODEC.fieldOf("position").forGetter(Session::position),
                    Vec3.CODEC.fieldOf("look").forGetter(Session::look),
                    Vec3.CODEC.fieldOf("velocity").forGetter(Session::velocity),
                    Codec.LONG.fieldOf("started").forGetter(Session::started),
                    IotaType.TYPED_CODEC.fieldOf("storage").forGetter(Session::storage)
                ).apply(builder, ::Session)
            }
        }
    }

    private class LampEnvironment(caster: ServerPlayer, hand: InteractionHand, val stack: ItemStack,
                                  initial: Session, val finale: Boolean) : PlayerBasedCastEnv(caster, hand) {
        var data = initial
            private set
        override fun getCastingHand() = castingHand
        override fun getPigment() = HexAPI.instance().getPigment(caster)

        override fun extractMediaEnvironment(cost: Long, simulate: Boolean): Long {
            if (caster.isCreative) return 0
            if (cost <= 0) return cost
            val lamp = stack.item as LampItem
            val left = lamp.getMedia(stack)
            val used = minOf(left, cost)
            if (!simulate) lamp.setMedia(stack, left - used)
            return cost - used
        }

        fun remember(value: Iota) {
            val next = data.copy(storage = value)
            if (!finale && stack.get(session.get()) === data) stack.set(session.get(), next)
            data = next
        }
    }

    private class NeedsLamp : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(DyeColor.YELLOW)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context) = error("hexical:needs_lamp")
        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>) = stack
    }
}
