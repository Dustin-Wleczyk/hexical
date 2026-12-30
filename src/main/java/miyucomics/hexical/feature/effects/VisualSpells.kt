package miyucomics.hexical.feature.effects

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getPositiveDoubleUnderInclusive
import at.petrak.hexcasting.api.casting.getPositiveIntUnderInclusive
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import net.minecraft.core.particles.ParticleOptions
import net.minecraft.world.phys.Vec3
import net.neoforged.neoforge.network.PacketDistributor

object VisualSpells {
    private const val PRICE = MediaConstants.DUST_UNIT / 100

    val sparkle = object : SpellAction {
        override val argc = 3
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val origin = args.getVec3(0, argc)
            env.assertVecInRange(origin)
            val color = vector(args, 1, argc)
            val lifetime = args.getPositiveIntUnderInclusive(2, 100, argc)
            return SpellAction.Result(Particle(origin, VisualParticles.Sparkle(color, lifetime)), PRICE, emptyList())
        }
    }

    val zap = object : SpellAction {
        override val argc = 3
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val origin = args.getVec3(0, argc)
            val end = args.getVec3(1, argc)
            env.assertVecInRange(origin)
            env.assertVecInRange(end)
            val color = vector(args, 2, argc)
            return SpellAction.Result(Particle(origin, VisualParticles.Zap(end.subtract(origin), color)), PRICE, emptyList())
        }
    }

    val confetti = object : SpellAction {
        override val argc = 2
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val origin = args.getVec3(0, argc)
            env.assertVecInRange(origin)
            val spread = when (args[1]) {
                is DoubleIota -> Confetti(origin, Vec3.ZERO, args.getPositiveDoubleUnderInclusive(1, 2.0, argc) / 2)
                is Vec3Iota -> {
                    val velocity = vector(args, 1, argc)
                    val speed = velocity.length()
                    if (speed > 2) throw MishapInvalidIota.of(args[1], 0, "small_vector")
                    Confetti(origin, velocity.normalize(), speed)
                }
                else -> throw MishapInvalidIota.of(args[1], 0, "number_or_vector")
            }
            return SpellAction.Result(spread, PRICE, emptyList())
        }
    }

    private fun vector(args: List<Iota>, index: Int, argc: Int): Vec3 {
        val vector = args.getVec3(index, argc)
        if (!vector.x.isFinite() || !vector.y.isFinite() || !vector.z.isFinite())
            throw MishapInvalidIota.ofType(args[index], argc - index - 1, "vector")
        return vector
    }

    private data class Particle(val origin: Vec3, val options: ParticleOptions) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            env.world.sendParticles(options, origin.x, origin.y, origin.z, 1, 0.0, 0.0, 0.0, 0.0)
        }
    }

    private data class Confetti(val origin: Vec3, val direction: Vec3, val speed: Double) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val level = env.world
            val payload = ConfettiBurst(level.random.nextLong(), origin, direction, speed)
            for (player in level.players()) {
                if (player.blockPosition().closerToCenterThan(origin, 32.0)) PacketDistributor.sendToPlayer(player, payload)
            }
        }
    }
}
