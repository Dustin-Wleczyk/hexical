package miyucomics.hexical.feature.misc

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import at.petrak.hexcasting.api.casting.mishaps.MishapBadLocation
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.mod.HexConfig
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3

object OpGreaterBlink : SpellAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val caster = env.castingEntity ?: throw MishapBadCaster()
        val offset = args.getVec3(0, argc)
        val forward = caster.lookAngle
        val pitch = (-caster.xRot + 90) * Mth.DEG_TO_RAD
        val yaw = -caster.yHeadRot * Mth.DEG_TO_RAD
        val pitchCosine = Mth.cos(pitch.toDouble()).toDouble()
        val up = Vec3(Mth.sin(yaw.toDouble()) * pitchCosine, Mth.sin(pitch.toDouble()).toDouble(),
            Mth.cos(yaw.toDouble()) * pitchCosine)
        val side = forward.cross(up).normalize()
        val worldOffset = side.scale(offset.x).add(up.scale(offset.y)).add(forward.scale(offset.z))
        val destination = caster.position().add(worldOffset)
        if (!HexConfig.server().canTeleportInThisDimension(env.world.dimension())) {
            throw MishapBadLocation(destination, "bad_dimension")
        }
        if (!worldOffset.lengthSqr().isFinite() || worldOffset.length() > 128) {
            throw MishapBadLocation(destination)
        }
        return SpellAction.Result(Spell(destination), MediaConstants.DUST_UNIT * 2,
            listOf(ParticleSpray.cloud(destination, 1.0)))
    }

    private data class Spell(val destination: Vec3) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val caster = env.castingEntity ?: throw MishapBadCaster()
            caster.teleportTo(destination.x, destination.y, destination.z)
        }
    }
}
