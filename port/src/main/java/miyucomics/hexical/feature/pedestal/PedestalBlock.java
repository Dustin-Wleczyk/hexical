package miyucomics.hexical.feature.pedestal;

import at.petrak.hexcasting.api.block.circle.BlockCircleComponent;
import at.petrak.hexcasting.api.casting.eval.env.CircleCastEnv;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import miyucomics.hexical.HexicalMain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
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
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;

public final class PedestalBlock extends BlockCircleComponent implements EntityBlock, SimpleWaterloggedBlock {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(HexicalMain.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HexicalMain.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, HexicalMain.MOD_ID);
    public static final DeferredBlock<PedestalBlock> PEDESTAL = BLOCKS.registerBlock("pedestal",
            properties -> new PedestalBlock(properties, false), PedestalBlock::pedestalProperties);
    public static final Map<DyeColor, DeferredBlock<PedestalBlock>> CARPETS = new EnumMap<>(DyeColor.class);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PedestalBlockEntity>> ENTITY =
            ENTITIES.register("pedestal", () -> new BlockEntityType<>(PedestalBlockEntity::new, PEDESTAL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PedestalBlockEntity>> CARPET_ENTITY =
            ENTITIES.register("carpeted_pedestal", () -> new BlockEntityType<>(PedestalBlockEntity::new,
                    CARPETS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)));
    public static final double DISPLAY_HEIGHT = 0.75;
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.NORTH, box(0, 0, 4, 16, 16, 16), Direction.SOUTH, box(0, 0, 0, 16, 16, 12),
            Direction.EAST, box(0, 0, 0, 12, 16, 16), Direction.WEST, box(4, 0, 0, 16, 16, 16),
            Direction.UP, box(0, 0, 0, 16, 12, 16), Direction.DOWN, box(0, 4, 0, 16, 16, 16));
    private final boolean carpeted;

    private static BlockBehaviour.Properties pedestalProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_TILES).strength(4f, 4f).noOcclusion();
    }

    public static void register(IEventBus bus) {
        ITEMS.registerSimpleBlockItem(PEDESTAL);
        for (var color : DyeColor.values()) {
            var block = BLOCKS.registerBlock(color.getSerializedName() + "_carpeted_pedestal",
                    properties -> new PedestalBlock(properties, true), PedestalBlock::pedestalProperties);
            CARPETS.put(color, block);
            ITEMS.registerSimpleBlockItem(block);
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
    }

    public PedestalBlock(Properties properties, boolean carpeted) {
        super(properties);
        this.carpeted = carpeted;
        registerDefaultState(defaultBlockState().setValue(ENERGIZED, false).setValue(BlockStateProperties.FACING, Direction.NORTH)
                .setValue(BlockStateProperties.WATERLOGGED, false));
    }

    public boolean carpeted() { return carpeted; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.FACING, BlockStateProperties.WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.FACING, context.getClickedFace())
                .setValue(BlockStateProperties.WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (state.getValue(BlockStateProperties.WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.get(state.getValue(BlockStateProperties.FACING));
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                     Player player, InteractionHand hand, BlockHitResult hit) {
        return use(level, pos, player, hand);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return use(level, pos, player, InteractionHand.MAIN_HAND);
    }

    private static InteractionResult use(Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof PedestalBlockEntity entity)) return InteractionResult.PASS;
        entity.interact(server, player, hand);
        return InteractionResult.SUCCESS;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos position, Direction side) {
        return level.getBlockEntity(position) instanceof PedestalBlockEntity pedestal ?
                AbstractContainerMenu.getRedstoneSignalFromContainer(pedestal) : 0;
    }

    @Override public Direction normalDir(BlockPos pos, BlockState state, Level level, int left) {
        return state.getValue(BlockStateProperties.FACING);
    }

    @Override public float particleHeight(BlockPos pos, BlockState state, Level level) { return (float) DISPLAY_HEIGHT; }

    @Override public boolean canEnterFromDirection(Direction enter, BlockPos pos, BlockState state, ServerLevel level) {
        return enter != normalDir(pos, state, level).getOpposite();
    }

    @Override public EnumSet<Direction> possibleExitDirections(BlockPos pos, BlockState state, Level level) {
        var directions = EnumSet.allOf(Direction.class);
        var normal = normalDir(pos, state, level);
        directions.remove(normal);
        directions.remove(normal.getOpposite());
        return directions;
    }

    @Override
    public ControlFlow acceptControlFlow(CastingImage image, CircleCastEnv env, Direction enter, BlockPos pos,
                                         BlockState state, ServerLevel level) {
        var directions = possibleExitDirections(pos, state, level);
        directions.remove(enter.getOpposite());
        if (level.getBlockEntity(pos) instanceof PedestalBlockEntity entity) image = entity.modifyImage(image);
        return new ControlFlow.Continue(image, directions.stream().map(direction -> exitPositionFromDirection(pos, direction)).toList());
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PedestalBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel world) || type != (carpeted ? CARPET_ENTITY.get() : ENTITY.get())) return null;
        return (ignored, pos, current, entity) -> {
            if (entity instanceof PedestalBlockEntity pedestal) pedestal.tick(world);
        };
    }
}
