package miyucomics.hexical.mixin;

import miyucomics.hexical.feature.redstone_pin.RedstonePins;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PistonBaseBlock.class)
abstract class RedstonePinPistons {
    @Inject(method = "getNeighborSignal", at = @At("HEAD"), cancellable = true)
    private void hexical$powerPinnedPiston(SignalGetter signals, BlockPos position, Direction pistonFace,
            CallbackInfoReturnable<Boolean> result) {
        if (signals instanceof ServerLevel world && RedstonePins.power(world, position) >= 0) {
            result.setReturnValue(true);
        }
    }
}
