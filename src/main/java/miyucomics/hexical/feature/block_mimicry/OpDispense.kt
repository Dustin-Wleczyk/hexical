package miyucomics.hexical.feature.block_mimicry

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getItemEntity
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.misc.MediaConstants
import miyucomics.hexical.mixin.prestidigitation.DispenserAccess
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.dispenser.BlockSource
import net.minecraft.core.dispenser.DispenseItemBehavior
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.ArrowItem
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.DispenserBlock
import net.minecraft.world.level.block.entity.DispenserBlockEntity
import net.minecraft.world.phys.Vec3

object OpDispense : SpellAction {
    override val argc = 3

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val item = args.getItemEntity(env.world, 0, argc)
        env.assertEntityInRange(item)
        val stack = item.item
        val behavior = (Blocks.DISPENSER as DispenserAccess).hexicalBehavior(env.world, stack)
        if (stack.isEmpty || behavior === DispenseItemBehavior.NOOP) {
            return SpellAction.Result(Noop, 0, emptyList())
        }

        val position = BlockPos.containing(args.getVec3(1, argc))
        val direction = args.mimicDirection(2)
        env.assertPosInRangeForEditing(position)
        env.assertPosInRangeForEditing(position.relative(direction))
        val cost = if (stack.item is ArrowItem) MediaConstants.CRYSTAL_UNIT else MediaConstants.DUST_UNIT / 2
        return SpellAction.Result(Dispense(item, position, direction), cost, emptyList())
    }

    private object Noop : RenderedSpell {
        override fun cast(env: CastingEnvironment) = Unit
    }

    private data class Dispense(val item: ItemEntity, val position: BlockPos, val direction: Direction) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            if (item.isRemoved || item.item.isEmpty || !env.canEditBlockAt(position)
                || !env.canEditBlockAt(position.relative(direction))) return

            val level = env.world
            val behavior = (Blocks.DISPENSER as DispenserAccess).hexicalBehavior(level, item.item)
            val state = Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, direction)
            val container = DispenserBlockEntity(position, state)
            val source = BlockSource(level, position, state, container)
            val remainder = behavior.dispense(source, item.item)
            if (remainder.isEmpty) item.discard() else item.item = remainder

            val center = Vec3.atCenterOf(position)
            for (slot in 0 until container.containerSize) {
                val extra = container.getItem(slot)
                if (!extra.isEmpty) level.addFreshEntity(ItemEntity(level, center.x, center.y, center.z, extra))
            }
        }
    }
}
