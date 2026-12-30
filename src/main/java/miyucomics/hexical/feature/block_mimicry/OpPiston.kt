package miyucomics.hexical.feature.block_mimicry

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.piston.PistonStructureResolver
import net.minecraft.world.level.gameevent.GameEvent
import net.minecraft.world.phys.Vec3

object OpPiston : SpellAction {
    override val argc = 2

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val start = BlockPos.containing(args.getVec3(0, argc))
        env.assertPosInRangeForEditing(start)
        val direction = args.mimicDirection(1)
        return SpellAction.Result(Push(start, direction), MediaConstants.DUST_UNIT / 8,
            listOf(ParticleSpray.cloud(Vec3.atCenterOf(start), 1.0)))
    }

    private data class Push(val start: BlockPos, val direction: Direction) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val level = env.world
            val plan = PistonStructureResolver(level, start.relative(direction.opposite), direction, true)
            if (!plan.resolve()) return

            val moved = plan.toPush.associateWith(level::getBlockState)
            val touched = plan.toDestroy + moved.keys + moved.keys.map { it.relative(direction) }
            if (touched.any { !level.isLoaded(it) || !level.worldBorder.isWithinBounds(it) || !env.canEditBlockAt(it) }) return

            for (pos in plan.toDestroy.asReversed()) level.destroyBlock(pos, true, env.castingEntity)
            val flags = Block.UPDATE_CLIENTS or Block.UPDATE_MOVE_BY_PISTON or Block.UPDATE_KNOWN_SHAPE
            for (pos in moved.keys) level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags)
            for ((pos, state) in moved.entries.toList().asReversed()) {
                val destination = pos.relative(direction)
                level.setBlock(destination, state, flags)
                level.gameEvent(GameEvent.BLOCK_CHANGE, destination, GameEvent.Context.of(state))
            }
            for (pos in touched.toSet()) {
                val state = level.getBlockState(pos)
                state.updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS)
                level.updateNeighborsAt(pos, state.block)
            }
            level.playSound(null, start, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.25f,
                level.random.nextFloat() * 0.25f + 0.6f)
        }
    }
}

internal fun List<Iota>.mimicDirection(index: Int): Direction {
    val offset = BlockPos.containing(getVec3(index, size))
    return Direction.entries.firstOrNull { it.stepX == offset.x && it.stepY == offset.y && it.stepZ == offset.z }
        ?: throw MishapInvalidIota.of(this[index], index, "axis_vector")
}
