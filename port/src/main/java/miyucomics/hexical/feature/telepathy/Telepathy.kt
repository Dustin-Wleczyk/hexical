package miyucomics.hexical.feature.telepathy

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getPlayer
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.misc.MediaConstants
import java.util.EnumMap
import java.util.function.Supplier
import miyucomics.hexical.HexicalMain
import miyucomics.hexical.feature.telepathy.PeripheralInput.Key
import net.minecraft.server.level.ServerPlayer
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.attachment.AttachmentType
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.registries.NeoForgeRegistries

object Telepathy {
    private class State {
        val pressedSince = EnumMap<Key, Long>(Key::class.java)
        var scroll = 0
    }

    private val keys = Key.entries
    private val knownKeys = keys.fold(0) { mask, key -> mask or key.mask() }
    private val attachments = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, HexicalMain.MOD_ID)
    private val input = attachments.register("peripheral_input") { -> AttachmentType.builder(Supplier(::State)).build() }

    fun register(bus: IEventBus) {
        attachments.register(bus)
        bus.addListener { event: RegisterPayloadHandlersEvent -> PeripheralInput.register(event) }
        NeoForge.EVENT_BUS.addListener { event: PlayerEvent.PlayerChangedDimensionEvent -> event.entity.removeData(input) }
        NeoForge.EVENT_BUS.addListener { event: PlayerEvent.PlayerLoggedOutEvent -> event.entity.removeData(input) }
    }

    @JvmStatic
    fun receive(player: ServerPlayer, message: PeripheralInput) {
        if (message.pressed() and knownKeys.inv() != 0) return
        if (!canRead(player)) {
            player.removeData(input)
            return
        }
        val state = player.getData(input)
        val now = player.level().gameTime
        val telepathyWasDown = Key.TELEPATHY in state.pressedSince
        for (key in keys) {
            if (message.pressed() and key.mask() == 0) state.pressedSince.remove(key)
            else state.pressedSince.putIfAbsent(key, now)
        }
        if (Key.TELEPATHY in state.pressedSince) {
            if (!telepathyWasDown) state.scroll = 0
            state.scroll = (state.scroll.toLong() + message.scroll()).coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
        }
    }

    private fun canRead(player: ServerPlayer) = player.isAlive && !player.isSpectator

    private fun duration(player: ServerPlayer, key: Key): DoubleIota {
        val state = if (canRead(player)) player.getExistingData(input).orElse(null) else null
        val since = state?.pressedSince?.get(key)
        return DoubleIota(if (since == null) -1.0 else (player.level().gameTime - since).toDouble())
    }

    fun self(key: Key): ConstMediaAction = object : ConstMediaAction {
        override val argc = 0
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val player = env.castingEntity as? ServerPlayer ?: return listOf(NullIota())
            return listOf(duration(player, key))
        }
    }

    fun other(key: Key): ConstMediaAction = object : ConstMediaAction {
        override val argc = 1
        override val mediaCost = MediaConstants.DUST_UNIT / 10
        override fun execute(args: List<Iota>, env: CastingEnvironment) =
            listOf(duration(args.getPlayer(env.world, 0, argc), key))
    }

    val scroll = object : ConstMediaAction {
        override val argc = 0
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val player = env.castingEntity as? ServerPlayer ?: return listOf(NullIota())
            val state = if (canRead(player)) player.getExistingData(input).orElse(null) else null
            return listOf(DoubleIota(state?.scroll?.toDouble() ?: 0.0))
        }
    }
}
