package miyucomics.hexical.feature.rotate

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadBlock
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.forge.casting.SpellPermissions
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.Vec3

object RotateBlock : SpellAction {
    override val argc = 2

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val pos = args.getBlockPos(0, argc)
        env.assertPosInRange(pos)
        val axis = args.getVec3(1, argc)
        val direction = Direction.entries.firstOrNull {
            it.stepX == axis.x.toInt() && it.stepY == axis.y.toInt() && it.stepZ == axis.z.toInt()
        } ?: throw MishapInvalidIota.of(args[1], 1, "axis_vector")
        val original = env.world.getBlockState(pos)
        val rotated = BlockRotationHandlers.modify(original, direction) ?: throw MishapBadBlock.of(pos, "rotatable")
        return SpellAction.Result(Rotate(pos, original, rotated), MediaConstants.DUST_UNIT / 8,
            listOf(ParticleSpray.burst(Vec3.atCenterOf(pos), 1.0)))
    }

    private data class Rotate(val pos: BlockPos, val original: BlockState, val rotated: BlockState) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val level = env.world
            if (!env.canEditBlockAt(pos) || level.getBlockState(pos) != original
                || !SpellPermissions.isBreakingAllowed(level, pos, original, env.castingEntity as? ServerPlayer)) return
            level.setBlockAndUpdate(pos, rotated)
        }
    }
}
