package miyucomics.hexical.feature.sentinel_defense

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.player.Sentinel
import at.petrak.hexcasting.forge.casting.CastingPlayerData
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.phys.Vec3

internal object SentinelDefense {
    val hunt = object : ConstMediaAction {
        override val argc = 1
        override val mediaCost = MediaConstants.DUST_UNIT / 100

        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val center = args.getVec3(0, argc)
            env.assertVecInRange(center)
            val match = nearest(env.world, center, 256.0) ?: return listOf(NullIota())
            return listOf(Vec3Iota(match.sentinel.position.subtract(center).normalize()))
        }
    }

    val exorcise = object : SpellAction {
        override val argc = 1

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val center = args.getVec3(0, argc)
            env.assertVecInRange(center)
            return SpellAction.Result(Exorcise(nearest(env.world, center, 0.01)), 3 * MediaConstants.CRYSTAL_UNIT,
                listOf(ParticleSpray.burst(center, 3.0)))
        }
    }

    private fun nearest(level: ServerLevel, center: Vec3, maxDistanceSquared: Double): Match? =
        level.players().asSequence().mapNotNull { owner ->
            val sentinel = CastingPlayerData.getSentinel(owner) ?: return@mapNotNull null
            val distance = sentinel.position.distanceToSqr(center)
            if (sentinel.extendsRange && sentinel.dimension == level.dimension() && distance <= maxDistanceSquared) {
                Match(owner, sentinel, distance)
            } else null
        }.minByOrNull { it.distanceSquared }

    private data class Match(val owner: ServerPlayer, val sentinel: Sentinel, val distanceSquared: Double)

    private data class Exorcise(val match: Match?) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val (owner, sentinel) = match ?: return
            if (!owner.isRemoved && owner.level() === env.world && CastingPlayerData.getSentinel(owner) == sentinel) {
                CastingPlayerData.setSentinel(owner, null)
            }
        }
    }
}
