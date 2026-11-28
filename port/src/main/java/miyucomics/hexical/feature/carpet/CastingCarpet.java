package miyucomics.hexical.feature.carpet;

import miyucomics.hexical.HexicalMain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WoolCarpetBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CastingCarpet extends WoolCarpetBlock {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(HexicalMain.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HexicalMain.MOD_ID);
    public static final DeferredBlock<CastingCarpet> BLOCK = BLOCKS.registerBlock("casting_carpet", CastingCarpet::new,
        () -> Properties.ofFullCopy(Blocks.CARPET.purple()));

    static {
        ITEMS.registerSimpleBlockItem(BLOCK);
    }

    private CastingCarpet(Properties properties) {
        super(DyeColor.PURPLE, properties);
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return Blocks.CARPET.purple().defaultBlockState().getFlammability(level, pos, face);
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return Blocks.CARPET.purple().defaultBlockState().getFireSpreadSpeed(level, pos, face);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }
}
