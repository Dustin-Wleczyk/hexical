package miyucomics.hexical.feature.sentinel_bed;

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironmentComponent;
import miyucomics.hexical.HexicalMain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class SentinelBedBlock extends Block {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(HexicalMain.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HexicalMain.MOD_ID);
    private static final DeferredRegister<PoiType> POIS = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, HexicalMain.MOD_ID);
    public static final DeferredBlock<SentinelBedBlock> BLOCK = BLOCKS.registerBlock("sentinel_bed", SentinelBedBlock::new,
        () -> Properties.ofFullCopy(Blocks.DEEPSLATE_TILES).strength(4.0F, 6.0F));

    static {
        ITEMS.registerSimpleBlockItem(BLOCK);
        POIS.register("sentinel_bed", () -> new PoiType(Set.copyOf(BLOCK.get().getStateDefinition().getPossibleStates()), 0, 1));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        POIS.register(bus);
        CastingEnvironment.addCreateEventListener((env, image) -> env.addExtension(new BedAmbit(env)));
    }

    private SentinelBedBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    private record BedAmbit(CastingEnvironment env) implements CastingEnvironmentComponent.IsVecInRange {
        private static final CastingEnvironmentComponent.Key<CastingEnvironmentComponent.IsVecInRange> KEY = new BedAmbitKey();

        private static final class BedAmbitKey implements CastingEnvironmentComponent.Key<CastingEnvironmentComponent.IsVecInRange> {}

        @Override public CastingEnvironmentComponent.Key<?> getKey() { return KEY; }

        @Override
        public boolean onIsVecInRange(Vec3 pos, boolean original) {
            return original || env.getWorld().getPoiManager().getType(BlockPos.containing(pos))
                .filter(holder -> holder.is(HexicalMain.id("sentinel_bed"))).isPresent();
        }
    }
}
