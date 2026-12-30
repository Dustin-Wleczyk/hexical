package miyucomics.hexical.feature.rotate

import net.minecraft.core.Direction
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BlockStateProperties

interface BlockRotationHandler {
    fun canHandle(state: BlockState, direction: Direction): Boolean
    fun handle(state: BlockState, direction: Direction): BlockState
}

object BlockRotationHandlers {
    private val extensions = mutableListOf<BlockRotationHandler>()

    fun register(handler: BlockRotationHandler) {
        extensions.add(handler)
    }

    fun modify(state: BlockState, direction: Direction): BlockState? {
        return when {
            state.hasProperty(BlockStateProperties.AXIS) ->
                state.setValue(BlockStateProperties.AXIS, direction.axis)
            state.hasProperty(BlockStateProperties.FACING) ->
                state.setValue(BlockStateProperties.FACING, direction)
            state.hasProperty(BlockStateProperties.FACING_HOPPER) && direction != Direction.UP ->
                state.setValue(BlockStateProperties.FACING_HOPPER, direction)
            state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && direction.axis.isHorizontal ->
                state.setValue(BlockStateProperties.HORIZONTAL_FACING, direction)
            state.hasProperty(BlockStateProperties.VERTICAL_DIRECTION) && direction.axis.isVertical ->
                state.setValue(BlockStateProperties.VERTICAL_DIRECTION, direction)
            else -> extensions.firstOrNull { it.canHandle(state, direction) }?.handle(state, direction)
        }
    }
}
