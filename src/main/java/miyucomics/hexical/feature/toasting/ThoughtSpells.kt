package miyucomics.hexical.feature.toasting

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getPlayer
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import at.petrak.hexcasting.api.misc.MediaConstants
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.network.PacketDistributor
import ram.talia.moreiotas.api.getItemStack

object ThoughtSpells {
    val send = message { player, value -> player.connection.send(ClientboundSetActionBarTextPacket(value)) }
    val shout = message { player, value -> player.connection.send(ClientboundSetTitleTextPacket(value)) }

    private fun message(deliver: (ServerPlayer, Component) -> Unit): SpellAction = object : SpellAction {
        override val argc = 1
        override fun hasCastingSound(env: CastingEnvironment) = false
        override fun awardsCastingStat(env: CastingEnvironment) = false

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val player = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()
            val value = args[0].display()
            return effect(0L) { deliver(player, value) }
        }
    }

    private fun effect(price: Long, deliver: () -> Unit) = SpellAction.Result(object : RenderedSpell {
        override fun cast(env: CastingEnvironment) = deliver()
    }, price, emptyList())

    val toast = object : SpellAction {
        override val argc = 4

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val recipient = args.getPlayer(env.world, 0, argc)
            val payload = ToastMessage(args[1].display(), args[2].display(), args.getItemStack(3, argc).copy())
            val price = if (recipient == env.castingEntity) 0L else MediaConstants.SHARD_UNIT
            return effect(price) { PacketDistributor.sendToPlayer(recipient, payload) }
        }
    }
}
