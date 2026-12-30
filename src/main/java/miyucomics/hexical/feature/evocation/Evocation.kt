package miyucomics.hexical.feature.evocation

import at.petrak.hexcasting.api.HexAPI
import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.PlayerBasedCastEnv
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import at.petrak.hexcasting.api.casting.mishaps.MishapOthersName
import at.petrak.hexcasting.api.casting.mishaps.MishapStackSize
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.api.utils.TreeList
import at.petrak.hexcasting.api.utils.validateIotaList
import miyucomics.hexical.HexicalMain
import net.minecraft.core.registries.Registries
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundSource
import net.minecraft.stats.Stats
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Player
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.attachment.AttachmentType
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.registries.NeoForgeRegistries
import java.util.function.Supplier

object Evocation {
    private const val PERIOD = 20
    private val enlightenment = net.minecraft.resources.Identifier.parse("hexcasting:enlightenment")
    private val attachments = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, HexicalMain.MOD_ID)
    private val program = attachments.register("evocation") { ->
        AttachmentType.builder(Supplier { emptyList<Iota>() })
            .serialize(IotaType.TYPED_CODEC.listOf().fieldOf("evocation_hex")) { it.isNotEmpty() }
            .copyOnDeath()
            .build()
    }
    private val active = attachments.register("evocation_active") { ->
        AttachmentType.builder(Supplier { false }).sync(ByteBufCodecs.BOOL).build()
    }
    private val heldTicks = attachments.register("evocation_held_ticks") { ->
        AttachmentType.builder(Supplier { 0L }).build()
    }

    private val sounds = DeferredRegister.create(Registries.SOUND_EVENT, HexicalMain.MOD_ID)
    private val murmur = sounds.register("evoking_murmur") { key -> SoundEvent.createVariableRangeEvent(key) }
    private val woosh = sounds.register("magic_wooshes") { key -> SoundEvent.createVariableRangeEvent(key) }

    @JvmStatic fun magicWoosh(): SoundEvent = woosh.get()
    private val statistics = DeferredRegister.create(Registries.CUSTOM_STAT, HexicalMain.MOD_ID)
    private val timesEvoked = statistics.register("evocation") { key -> key }

    fun register(bus: IEventBus) {
        attachments.register(bus)
        sounds.register(bus)
        statistics.register(bus)
        bus.addListener { event: RegisterPayloadHandlersEvent -> EvocationInput.register(event) }
        NeoForge.EVENT_BUS.addListener { event: PlayerTickEvent.Post ->
            (event.entity as? ServerPlayer)?.let(::tick)
        }
        NeoForge.EVENT_BUS.addListener { event: PlayerEvent.PlayerChangedDimensionEvent ->
            (event.entity as? ServerPlayer)?.let(::stop)
        }
        NeoForge.EVENT_BUS.addListener { event: PlayerEvent.PlayerLoggedOutEvent ->
            (event.entity as? ServerPlayer)?.let(::stop)
        }
    }

    @JvmStatic fun isActive(player: Player): Boolean = player.getData(active)
    private fun canEvoke(player: ServerPlayer): Boolean {
        if (!player.isAlive || player.isSpectator) return false
        val gate = player.level().server.advancements.get(enlightenment) ?: return false
        return player.advancements.getOrStartProgress(gate).isDone
    }

    @JvmStatic
    fun setHeld(player: ServerPlayer, held: Boolean) {
        if (!held) {
            stop(player)
        } else if (!isActive(player) && canEvoke(player)) {
            player.setData(heldTicks, 0L)
            player.setData(active, true)
            player.level().playSound(null, player, murmur.get(), SoundSource.PLAYERS, 1f, 1f)
        }
    }

    private fun stop(player: ServerPlayer) {
        if (!isActive(player)) return
        player.setData(active, false)
        player.removeData(heldTicks)
    }

    private fun tick(player: ServerPlayer) {
        if (!isActive(player)) return
        if (!canEvoke(player)) {
            stop(player)
            return
        }
        val elapsed = player.getData(heldTicks) + 1
        player.setData(heldTicks, elapsed)
        if (elapsed % PERIOD != 0L) return

        val hand = if (!player.mainHandItem.isEmpty && player.offhandItem.isEmpty) InteractionHand.OFF_HAND
            else InteractionHand.MAIN_HAND
        val world = player.level()
        player.awardStat(Stats.CUSTOM.get(timesEvoked.get()))
        val instructions = validateIotaList(TreeList.from(player.getData(program)), world)
        CastingVM(CastingImage(), EvocationEnvironment(player, hand)).queueExecuteAndWrapIotas(instructions, world)
        world.playSound(null, player, woosh.get(), SoundSource.PLAYERS, 1f, 1f)
    }

    val read = object : ConstMediaAction {
        override val argc = 0
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val player = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()
            return listOf(ListIota(validateIotaList(TreeList.from(player.getData(program)), env.world)))
        }
    }

    val duration = object : ConstMediaAction {
        override val argc = 0
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val player = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()
            return listOf(DoubleIota(if (isActive(player)) player.getData(heldTicks).toDouble() else -1.0))
        }
    }

    val write = object : SpellAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val player = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()
            val instructions = args.getList(0, argc).toList()
            MishapOthersName.getTrueNameMishapFromDatum(env.world, args[0], player)?.let { throw it }
            if (IotaType.isTooLargeToSerialize(instructions)) throw MishapStackSize()
            val spell = object : RenderedSpell {
                override fun cast(env: CastingEnvironment) {
                    if (instructions.isEmpty()) player.removeData(program) else player.setData(program, instructions)
                }
            }
            return SpellAction.Result(spell, MediaConstants.CRYSTAL_UNIT, emptyList())
        }
    }

    private class EvocationEnvironment(player: ServerPlayer, hand: InteractionHand) : PlayerBasedCastEnv(player, hand) {
        override fun getCastingHand(): InteractionHand = castingHand
        override fun getPigment(): FrozenPigment = HexAPI.instance().getPigment(caster)
        override fun produceParticles(particles: ParticleSpray, pigment: FrozenPigment) = Unit
        override fun extractMediaEnvironment(costLeft: Long, simulate: Boolean): Long =
            if (caster.isCreative) 0 else extractMediaFromInventory(costLeft, canOvercast(), simulate)
    }
}
