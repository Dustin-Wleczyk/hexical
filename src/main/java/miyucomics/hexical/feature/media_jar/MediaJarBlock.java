package miyucomics.hexical.feature.media_jar;

import at.petrak.hexcasting.api.misc.MediaConstants;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.transmuting.TransmutingHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MediaJarBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
    public static final long MAX_CAPACITY = MediaConstants.CRYSTAL_UNIT * 64;
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 14, 13);

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(HexicalMain.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HexicalMain.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, HexicalMain.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, HexicalMain.MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredBlock<MediaJarBlock> BLOCK =
        BLOCKS.registerBlock("media_jar", MediaJarBlock::new, () -> BlockBehaviour.Properties.of()
            .sound(SoundType.GLASS).noOcclusion().emissiveRendering(state -> true).lightLevel(state -> 15).noLootTable());
    public static final net.neoforged.neoforge.registries.DeferredItem<MediaJarItem> ITEM =
        ITEMS.registerItem("media_jar", properties -> new MediaJarItem(BLOCK.get(), properties), properties -> properties.stacksTo(1));
    public static final net.neoforged.neoforge.registries.DeferredHolder<BlockEntityType<?>, BlockEntityType<MediaJarBlockEntity>> ENTITY =
        ENTITIES.register("media_jar", () -> new BlockEntityType<>(MediaJarBlockEntity::new, BLOCK.get()));
    private static final java.util.function.Supplier<SoundEvent> MELT = SOUNDS.register("amethyst_melt",
        () -> SoundEvent.createVariableRangeEvent(HexicalMain.id("amethyst_melt")));
    private static final java.util.function.Supplier<SoundEvent> DUNK = SOUNDS.register("item_dunks",
        () -> SoundEvent.createVariableRangeEvent(HexicalMain.id("item_dunks")));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        SOUNDS.register(bus);
    }

    private MediaJarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.WATERLOGGED, false));
    }

    @Override public MediaJarBlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MediaJarBlockEntity(pos, state); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.WATERLOGGED,
            context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     net.minecraft.core.Direction direction, BlockPos adjacent, BlockState neighbor,
                                     net.minecraft.util.RandomSource random) {
        if (state.getValue(BlockStateProperties.WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, level, ticks, pos, direction, adjacent, neighbor, random);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof MediaJarBlockEntity jar) {
            var result = jar.process(server, stack);
            if (result.kind() == TransmutingHelper.Kind.PASS) return InteractionResult.FAIL;
            result.output().forEach(output -> player.getInventory().placeItemBackInInventory(output, net.minecraft.util.Prediction.SERVER_ONLY));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof MediaJarBlockEntity jar) {
            jar.setMedia(ITEM.get().getMedia(stack));
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof MediaJarBlockEntity jar) {
            ItemStack stack = new ItemStack(ITEM.get());
            ITEM.get().setMedia(stack, jar.getMedia());
            jar.preserveUnreadableItem(stack);
            popResource(level, pos, stack);
            popResource(level, pos, jar.removeItemNoUpdate(0));
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    static void playSound(ServerLevel level, BlockPos pos, TransmutingHelper.Kind kind) {
        if (kind != TransmutingHelper.Kind.PASS) {
            level.playSound(null, pos, kind == TransmutingHelper.Kind.ABSORBED_MEDIA ? MELT.get() : DUNK.get(),
                SoundSource.BLOCKS, 1, 1);
        }
    }
}
