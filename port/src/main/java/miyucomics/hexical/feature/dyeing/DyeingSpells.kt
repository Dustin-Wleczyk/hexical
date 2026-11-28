package miyucomics.hexical.feature.dyeing

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.utils.TreeList
import at.petrak.hexcasting.forge.casting.SpellPermissions
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerPlayer
import net.minecraft.util.ARGB
import net.minecraft.util.ProblemReporter
import net.minecraft.world.entity.Entity
import net.minecraft.world.item.DyeColor
import net.minecraft.world.level.block.AbstractBedBlock
import net.minecraft.world.level.block.BedBlock
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.TagValueInput
import net.minecraft.world.phys.Vec3
import ram.talia.moreiotas.api.casting.iota.ItemTypeIota

internal object DyeingSpells {
    val inspect = object : ConstMediaAction {
        override val argc = 1

        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val color = when (val input = args[0]) {
                is ItemTypeIota -> input.either.map(DyeFamilies::color, DyeFamilies::color)
                is Vec3Iota -> {
                    val pos = args.getBlockPos(0, argc)
                    env.assertPosInRange(pos)
                    DyeFamilies.color(env.world.getBlockState(pos).block)
                }
                is EntityIota -> {
                    val entity = args.getEntity(env.world, 0, argc)
                    env.assertEntityInRange(entity)
                    DyeingEntityRegistry.getColor(entity)
                }
                else -> throw MishapInvalidIota.of(input, 0, "containing_dye")
            }
            return listOf(if (color == null) NullIota() else DyeIota(color))
        }
    }

    val translate = object : ConstMediaAction {
        override val argc = 1

        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val color = dye(args[0], 0).coloredDye().textureDiffuseColor
            return listOf(Vec3Iota(Vec3(ARGB.redFloat(color).toDouble(), ARGB.greenFloat(color).toDouble(),
                ARGB.blueFloat(color).toDouble())))
        }
    }

    val apply = object : SpellAction {
        override val argc = 2

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val dye = dye(args[1], 1).dye
            return when (val input = args[0]) {
                is EntityIota -> {
                    val entity = args.getEntity(env.world, 0, argc)
                    env.assertEntityInRange(entity)
                    val handler = DyeingEntityRegistry.resolve(entity, dye) ?: throw Undyeable(entity.position())
                    result(RecolorEntity(entity, dye, handler), entity.position())
                }
                is Vec3Iota -> {
                    val pos = args.getBlockPos(0, argc)
                    env.assertPosInRange(pos)
                    val original = env.world.getBlockState(pos)
                    val replacement = DyeFamilies.recolor(original.block, dye) ?: throw Undyeable(Vec3.atCenterOf(pos))
                    val changes = changes(env, pos, original, replacement)
                    result(RecolorBlocks(changes), Vec3.atCenterOf(pos))
                }
                else -> throw MishapInvalidIota.of(input, 1, "entity_or_vector")
            }
        }
    }

    private fun dye(iota: Iota, index: Int) =
        iota as? DyeIota ?: throw MishapInvalidIota.of(iota, index, "dye")

    private fun result(spell: RenderedSpell, pos: Vec3) = SpellAction.Result(spell, MediaConstants.DUST_UNIT / 8,
        listOf(ParticleSpray.cloud(pos, 1.0)))

    private fun changes(env: CastingEnvironment, pos: BlockPos, original: BlockState, replacement: Block): List<BlockChange> {
        val first = BlockChange(pos, original, replacement.withPropertiesOf(original))
        val changes = if (original.block is BedBlock) {
            val direction = AbstractBedBlock.getConnectedDirection(original)
            val otherPos = pos.relative(direction)
            val other = env.world.getBlockState(otherPos)
            if (replacement !is BedBlock || other.block != original.block
                || AbstractBedBlock.getConnectedDirection(other) != direction.opposite) {
                throw Undyeable(Vec3.atCenterOf(pos))
            }
            listOf(first, BlockChange(otherPos, other, replacement.withPropertiesOf(other)))
        } else {
            if (replacement is BedBlock) throw Undyeable(Vec3.atCenterOf(pos))
            listOf(first)
        }
        for (change in changes) {
            val entity = env.world.getBlockEntity(change.pos)
            if (entity != null && !entity.type.isValid(change.replacement)) {
                throw Undyeable(Vec3.atCenterOf(change.pos))
            }
        }
        return changes
    }

    private data class BlockChange(val pos: BlockPos, val original: BlockState, val replacement: BlockState)

    private data class RecolorBlocks(val changes: List<BlockChange>) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val level = env.world
            val caster = env.castingEntity as? ServerPlayer
            if (changes.any {
                    !env.canEditBlockAt(it.pos) || level.getBlockState(it.pos) != it.original
                        || !SpellPermissions.isBreakingAllowed(level, it.pos, it.original, caster)
                }) return

            val changed = changes.filter { it.original != it.replacement }
            val saved = changed.associate { it.pos to level.getBlockEntity(it.pos)?.saveWithoutMetadata(level.registryAccess()) }
            val flags = Block.UPDATE_CLIENTS or Block.UPDATE_KNOWN_SHAPE or Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS
            for ((pos, _, replacement) in changed) {
                level.setBlock(pos, replacement, flags)
                val tag = saved[pos]
                if (tag != null) {
                    val entity = level.getBlockEntity(pos) ?: continue
                    entity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag))
                    entity.setChanged()
                    level.sendBlockUpdated(pos, replacement, replacement, Block.UPDATE_CLIENTS)
                }
            }
            for ((pos, _, replacement) in changed) {
                replacement.updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS)
                level.updateNeighborsAt(pos, replacement.block)
            }
        }
    }

    private data class RecolorEntity(val entity: Entity, val dye: DyeOption, val handler: DyeEntityHandler<*>) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            if (!entity.isRemoved && entity.level() === env.world) handler.applyTo(entity, dye)
        }
    }

    private class Undyeable(val position: Vec3) : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(DyeColor.WHITE)
        override fun particleSpray(env: CastingEnvironment) = ParticleSpray.burst(position, 1.0)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context) = error("hexical:can_not_dye")
        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>) = stack
    }
}
