package miyucomics.hexical.feature.hex_candle;

import miyucomics.hexical.HexicalMain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class HexCandleBlock extends CandleBlock implements EntityBlock {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(HexicalMain.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HexicalMain.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, HexicalMain.MOD_ID);

    public static final DeferredBlock<HexCandleBlock> BLOCK = BLOCKS.registerBlock("hex_candle", HexCandleBlock::new,
        () -> Properties.ofFullCopy(Blocks.CANDLE).mapColor(MapColor.COLOR_PURPLE));
    public static final DeferredBlock<HexCandleCakeBlock> CAKE = BLOCKS.registerBlock("hex_candle_cake",
        properties -> new HexCandleCakeBlock(BLOCK.get(), properties), () -> Properties.ofFullCopy(Blocks.CANDLE_CAKE));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HexCandleBlockEntity>> CANDLE_ENTITY =
        ENTITIES.register("hex_candle", () -> new BlockEntityType<>(HexCandleBlockEntity::newCandle, BLOCK.get()));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HexCandleBlockEntity>> CAKE_ENTITY =
        ENTITIES.register("hex_candle_cake", () -> new BlockEntityType<>(HexCandleBlockEntity::newCake, CAKE.get()));

    static {
        ITEMS.registerSimpleBlockItem(BLOCK);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
    }

    private HexCandleBlock(Properties properties) { super(properties); }

    @Override public HexCandleBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return HexCandleBlockEntity.newCandle(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.isShiftKeyDown() && state.getValue(LIT)
            && HexCandleBlockEntity.applyPigment(stack, level, pos, player)) return InteractionResult.SUCCESS;
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) HexCandleBlockEntity.emitParticles(level, pos, getParticleOffsets(state), random);
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        if (state.getValue(WATERLOGGED) || !fluid.is(Fluids.WATER)) return false;
        level.setBlock(pos, state.setValue(WATERLOGGED, true), Block.UPDATE_ALL);
        level.scheduleTick(pos, fluid.getType(), fluid.getType().getTickDelay(level));
        return true;
    }
}
