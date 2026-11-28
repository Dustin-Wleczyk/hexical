package miyucomics.hexical.feature.shader

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import net.minecraft.server.level.ServerPlayer
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.network.PacketDistributor
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent

class ShaderSpell(private val effect: ShaderSelection.Effect) : SpellAction {
    override val argc = 0
    override fun awardsCastingStat(env: CastingEnvironment) = false
    override fun hasCastingSound(env: CastingEnvironment) = false

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val player = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()
        return SpellAction.Result(object : RenderedSpell {
            override fun cast(env: CastingEnvironment) = select(player, effect)
        }, 0, emptyList())
    }

    companion object {
        fun register(bus: IEventBus) {
            bus.addListener { event: RegisterPayloadHandlersEvent ->
                event.registrar("1").playToClient(ShaderSelection.TYPE, ShaderSelection.CODEC)
            }
            NeoForge.EVENT_BUS.addListener { event: PlayerEvent.PlayerRespawnEvent ->
                if (!event.isEndConquered) {
                    (event.entity as? ServerPlayer)?.let { select(it, ShaderSelection.Effect.CLEAR) }
                }
            }
        }

        private fun select(player: ServerPlayer, effect: ShaderSelection.Effect) =
            PacketDistributor.sendToPlayer(player, ShaderSelection(effect))
    }
}
