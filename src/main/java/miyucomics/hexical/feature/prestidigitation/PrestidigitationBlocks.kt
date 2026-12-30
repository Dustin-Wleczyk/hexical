package miyucomics.hexical.feature.prestidigitation

import at.petrak.hexcasting.api.casting.circles.BlockEntityAbstractImpetus
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import miyucomics.hexical.mixin.prestidigitation.ConcretePowderAccess
import miyucomics.hexical.mixin.prestidigitation.DispenserAccess
import miyucomics.hexical.mixin.prestidigitation.FurnaceAccess
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.tags.BlockTags
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.BlockTransformers
import net.minecraft.world.level.block.AbstractCandleBlock
import net.minecraft.world.level.block.AbstractFurnaceBlock
import net.minecraft.world.level.block.BeehiveBlock
import net.minecraft.world.level.block.BellBlock
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.ButtonBlock
import net.minecraft.world.level.block.CampfireBlock
import net.minecraft.world.level.block.ConcretePowderBlock
import net.minecraft.world.level.block.DispenserBlock
import net.minecraft.world.level.block.DoorBlock
import net.minecraft.world.level.block.FenceGateBlock
import net.minecraft.world.level.block.LeverBlock
import net.minecraft.world.level.block.NoteBlock
import net.minecraft.world.level.block.SweetBerryBushBlock
import net.minecraft.world.level.block.TrapDoorBlock
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity
import net.minecraft.world.level.block.entity.BeehiveBlockEntity
import net.minecraft.world.level.block.entity.JukeboxBlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BellAttachType
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf
import net.minecraft.world.level.gameevent.GameEvent

internal object PrestidigitationBlocks {
    fun resolve(env: CastingEnvironment, pos: BlockPos, state: BlockState): (() -> Unit)? {
        val world = env.world
        val caster = env.castingEntity
        val player = caster as? Player
        val block = state.block
        val blockEntity = world.getBlockEntity(pos)

        val structuralEffect: (() -> Unit)? = when {
            state.`is`(Blocks.COMPARATOR) -> ({ world.setBlockAndUpdate(pos, state.cycle(BlockStateProperties.MODE_COMPARATOR)) })
            state.`is`(Blocks.PUMPKIN) -> ({
                val facing = Direction.Plane.HORIZONTAL.getRandomDirection(world.random)
                world.setBlockAndUpdate(pos, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing))
            })
            block is ButtonBlock -> ({ block.press(state, world, pos, player) })
            state.`is`(BlockTags.FIRE) -> ({ world.removeBlock(pos, false) })
            state.`is`(BlockTags.SOUL_FIRE_BASE_BLOCKS) && world.isEmptyBlock(pos.above()) -> {
                env.assertPosInRangeForEditing(pos.above())
                ({
                    val above = pos.above()
                    if (env.canEditBlockAt(above) && world.isEmptyBlock(above)) world.setBlockAndUpdate(above, Blocks.SOUL_FIRE.defaultBlockState())
                })
            }
            state.`is`(BlockTags.PRESSURE_PLATES) -> {
                val pressed = when {
                    state.hasProperty(BlockStateProperties.POWERED) -> state.cycle(BlockStateProperties.POWERED)
                    state.hasProperty(BlockStateProperties.POWER) -> state.setValue(BlockStateProperties.POWER,
                        if (state.getValue(BlockStateProperties.POWER) == 0) 1 else 0)
                    else -> return null
                }
                ({
                    world.setBlockAndUpdate(pos, pressed)
                    world.updateNeighborsAt(pos.below(), block)
                })
            }
            state.`is`(BlockTags.CAULDRONS) -> ({ world.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState()) })
            state.`is`(BlockTags.CANDLES) || state.`is`(BlockTags.CANDLE_CAKES) || state.`is`(BlockTags.CAMPFIRES) ->
                flame(env, pos, state, player)
            block is DoorBlock -> {
                val other = if (state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) pos.above() else pos.below()
                env.assertPosInRangeForEditing(other)
                ({ if (env.canEditBlockAt(other)) block.setOpen(caster, world, state, pos, !state.getValue(DoorBlock.OPEN)) })
            }
            block is TrapDoorBlock || block is FenceGateBlock -> ({
                val toggled = state.cycle(BlockStateProperties.OPEN)
                world.setBlockAndUpdate(pos, toggled)
                world.gameEvent(caster, if (toggled.getValue(BlockStateProperties.OPEN)) GameEvent.BLOCK_OPEN else GameEvent.BLOCK_CLOSE, pos)
            })
            block is BeehiveBlock && state.getValue(BeehiveBlock.HONEY_LEVEL) == 5 -> ({
                world.playSound(null, pos, SoundEvents.BEEHIVE_SHEAR, SoundSource.BLOCKS, 1f, 1f)
                BeehiveBlock.dropHoneycomb(world, ItemStack(Items.SHEARS), state, blockEntity, caster, pos)
                block.releaseBeesAndResetHoneyLevel(world, state, pos, player, BeehiveBlockEntity.BeeReleaseStatus.BEE_RELEASED)
                world.gameEvent(caster, GameEvent.SHEAR, pos)
            })
            block is NoteBlock -> ({
                world.blockEvent(pos, block, 0, 0)
                world.gameEvent(caster, GameEvent.NOTE_BLOCK_PLAY, pos)
            })
            block is BellBlock -> ({
                val facing = state.getValue(BellBlock.FACING)
                val attachment = state.getValue(BellBlock.ATTACHMENT)
                val ring = if (attachment == BellAttachType.SINGLE_WALL || attachment == BellAttachType.DOUBLE_WALL) facing.clockWise else facing
                block.attemptToRing(caster, world, pos, ring)
            })
            block is DispenserBlock -> ({ (block as DispenserAccess).hexicalDispense(world, state, pos) })
            state.`is`(Blocks.TNT) -> ({
                if (state.onCaughtFire(world, pos, null, caster, ItemStack.EMPTY)) world.removeBlock(pos, false)
            })
            blockEntity is BlockEntityAbstractImpetus && caster is ServerPlayer -> ({ blockEntity.startExecution(caster) })
            block is ConcretePowderBlock && caster is ServerPlayer -> ({
                world.setBlockAndUpdate(pos, (block as ConcretePowderAccess).hexicalConcrete().defaultBlockState())
            })
            blockEntity is AbstractFurnaceBlockEntity -> ({
                val access = blockEntity as FurnaceAccess
                val fuel = (access.hexicalRemaining().toLong() + AbstractFurnaceBlockEntity.BURN_TIME_STANDARD)
                    .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                access.hexicalSetRemaining(fuel)
                access.hexicalSetTotal(fuel)
                world.setBlockAndUpdate(pos, state.setValue(AbstractFurnaceBlock.LIT, true))
                blockEntity.setChanged()
            })
            state.`is`(Blocks.DRAGON_EGG) -> ({ moveEgg(env, pos, state) })
            block is SweetBerryBushBlock -> ({
                val berries = 1 + world.random.nextInt(2) + if (state.getValue(SweetBerryBushBlock.AGE) == 3) 1 else 0
                Block.popResource(world, pos, ItemStack(Items.SWEET_BERRIES, berries))
                world.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1f, 0.8f + world.random.nextFloat() * 0.4f)
                val picked = state.setValue(SweetBerryBushBlock.AGE, 1)
                world.setBlock(pos, picked, Block.UPDATE_CLIENTS)
                world.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(caster, picked))
            })
            blockEntity is JukeboxBlockEntity -> ({ blockEntity.popOutTheItem() })
            else -> null
        }
        if (structuralEffect != null) return structuralEffect

        val stripped = world.registryAccess().get(BlockTransformers.AXE).orElse(null)?.value()?.transforms()
            ?.firstOrNull { it.sound() == SoundEvents.AXE_STRIP }
            ?.blockStateProvider()?.value()?.getOptionalState(world, world.random, pos)
        val flattened = if (state.`is`(BlockTags.TURNS_INTO_DIRT_PATH)) Blocks.DIRT_PATH.defaultBlockState() else null
        val changed = stripped ?: flattened ?: PrestidigitationData.result(state) ?: return null
        if (block is LeverBlock && changed == state.cycle(LeverBlock.POWERED)) return { block.pull(state, world, pos, player) }
        return { world.setBlockAndUpdate(pos, changed) }
    }

    private fun flame(env: CastingEnvironment, pos: BlockPos, state: BlockState, player: Player?): (() -> Unit)? {
        if (!state.hasProperty(BlockStateProperties.LIT)) return null
        val lit = state.getValue(BlockStateProperties.LIT)
        return {
            val world = env.world
            if (lit && state.block is AbstractCandleBlock) {
                AbstractCandleBlock.extinguish(player, state, world, pos)
            } else {
                if (lit && state.block is CampfireBlock) CampfireBlock.douse(env.castingEntity, world, pos, state)
                val toggled = state.setValue(BlockStateProperties.LIT, !lit)
                world.setBlockAndUpdate(pos, toggled)
                if (!lit) world.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(env.castingEntity, toggled))
            }
        }
    }

    private fun moveEgg(env: CastingEnvironment, pos: BlockPos, state: BlockState) {
        val world = env.world
        val random = world.random
        repeat(1000) {
            val dest = pos.offset(random.nextInt(16) - random.nextInt(16), random.nextInt(8) - random.nextInt(8),
                random.nextInt(16) - random.nextInt(16))
            if (world.worldBorder.isWithinBounds(dest) && world.isEmptyBlock(dest) && env.canEditBlockAt(dest)
                && world.setBlockAndUpdate(dest, state)) {
                world.removeBlock(pos, false)
                return
            }
        }
    }
}
