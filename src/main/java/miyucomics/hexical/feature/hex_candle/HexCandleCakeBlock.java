package miyucomics.hexical.feature.hex_candle;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class HexCandleCakeBlock extends CandleCakeBlock implements EntityBlock {
    HexCandleCakeBlock(CandleBlock candle, Properties properties) { super(candle, properties); }

    @Override public HexCandleBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return HexCandleBlockEntity.newCake(pos, state);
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
}
