package miyucomics.hexical.mixin;

import miyucomics.hexical.feature.sentinel_bed.SentinelBedBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.goal.CatSitOnBlockGoal;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CatSitOnBlockGoal.class)
abstract class CatSitOnBlockGoalMixin {
    @Inject(method = "isValidTarget", at = @At("RETURN"), cancellable = true)
    private void hexical$allowSentinelBed(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValue() || !level.isEmptyBlock(pos.above())) return;
        var state = level.getBlockState(pos);
        if (state.is(SentinelBedBlock.BLOCK.get()) && state.getValue(BlockStateProperties.FACING) == Direction.UP) {
            result.setReturnValue(true);
        }
    }
}
