package miyucomics.hexical.feature.rotate

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getDouble
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.PositionMoveRotation
import net.minecraft.world.entity.Relative
import net.minecraft.world.entity.player.Player
import net.minecraft.world.phys.Vec3

object RotateEntity : SpellAction {
    override val argc = 3

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val target = args.getEntity(env.world, 0, argc)
        val yaw = angle(args, 1)
        val pitch = angle(args, 2)
        val cost = when (target) {
            env.castingEntity -> 0L
            is Player -> MediaConstants.CRYSTAL_UNIT
            else -> MediaConstants.DUST_UNIT / 2
        }
        return SpellAction.Result(Rotate(target, yaw, pitch), cost, listOf(ParticleSpray.burst(target.eyePosition, 1.0)))
    }

    private fun angle(args: List<Iota>, index: Int): Float {
        val degrees = Math.toDegrees(args.getDouble(index, argc)).toFloat()
        if (!degrees.isFinite()) throw MishapInvalidIota.of(args[index], index, "double")
        return degrees
    }

    private data class Rotate(val target: Entity, val yaw: Float, val pitch: Float) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            if (target.isRemoved || target.level() !== env.world) return
            val nextHead = target.yHeadRot + yaw
            val nextBody = (target as? LivingEntity)?.let { it.yBodyRot + yaw }
            val nextYaw = target.yRot + yaw
            val nextPitch = target.xRot + pitch
            target.yRotO = target.yRot
            target.xRotO = target.xRot
            if (target is ServerPlayer) {
                val movement = target.deltaMovement
                target.connection.teleport(PositionMoveRotation(target.position(), Vec3.ZERO, nextYaw, nextPitch),
                    Relative.direction(true, true, true))
                target.deltaMovement = movement
            } else {
                target.yRot = nextYaw
                target.xRot = nextPitch
            }
            target.yHeadRot = nextHead
            if (nextBody != null) target.setYBodyRot(nextBody)
        }
    }
}
