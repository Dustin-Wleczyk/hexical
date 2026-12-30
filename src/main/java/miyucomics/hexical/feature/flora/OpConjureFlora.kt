package miyucomics.hexical.feature.flora

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadBlock
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import miyucomics.hexpose.iotas.getBlockType
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.BlockTags
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.DoublePlantBlock
import net.minecraft.world.level.block.FlowerPotBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.phys.Vec3

object OpConjureFlora : SpellAction {
    override val argc = 2

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val pos = args.getBlockPos(0, argc)
        env.assertPosInRangeForEditing(pos)

        val species = args.getBlockType(1, argc)
        val recipe = env.world.recipeAccess().recipeMap().byType(ConjureFloraRecipe.TYPE.get())
            .firstOrNull { it.value().block().block == species }?.value()
            ?: throw MishapInvalidIota.of(args[1], 0, "conjurable_flora_id")
        val plant = recipe.block()
        val target = env.world.getBlockState(pos)
        val potted = if (target.`is`(BlockTags.FLOWER_POTS)) {
            (target.block as? FlowerPotBlock)?.emptyPot?.getFullPot(species)?.defaultBlockState()?.takeUnless { it.isAir }
        } else null
        val amount = BlockStateProperties.FLOWER_AMOUNT
        val effect = when {
            potted != null -> Plant(pos, target, potted)
            target.`is`(species) && target.hasProperty(amount) && target.getValue(amount) < 4 ->
                Plant(pos, target, target.setValue(amount, target.getValue(amount) + 1))
            else -> {
                if (!target.canBeReplaced()) throw MishapBadBlock.of(pos, "flower_spawnable")
                val upper = if (plant.block is DoublePlantBlock) pos.above() else null
                if (upper != null) {
                    env.assertPosInRangeForEditing(upper)
                    if (!env.world.getBlockState(upper).canBeReplaced()) throw MishapBadBlock.of(upper, "flower_spawnable")
                }
                if (!hasSupport(env.world, pos)) throw MishapBadBlock.of(pos.below(), "solid_platform")
                Plant(pos, target, plant, onGround = true)
            }
        }
        return SpellAction.Result(effect, recipe.cost(), listOf(ParticleSpray.cloud(Vec3.atCenterOf(pos), 1.0)))
    }

    private fun hasSupport(world: ServerLevel, pos: BlockPos): Boolean =
        world.getBlockState(pos.below()).isFaceSturdy(world, pos.below(), Direction.UP)

    private data class Plant(val pos: BlockPos, val original: BlockState, val plant: BlockState,
                             val onGround: Boolean = false) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val world = env.world
            if (!env.canEditBlockAt(pos) || world.getBlockState(pos) != original || (onGround && !hasSupport(world, pos))) return
            if (onGround && plant.block is DoublePlantBlock) {
                val upper = pos.above()
                if (!env.canEditBlockAt(upper) || !world.getBlockState(upper).canBeReplaced()) return
                DoublePlantBlock.placeAt(world, plant, pos, Block.UPDATE_CLIENTS or Block.UPDATE_KNOWN_SHAPE)
            } else {
                world.setBlockAndUpdate(pos, plant)
            }
        }
    }
}
