package miyucomics.hexical.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import miyucomics.hexical.feature.redstone_pin.RedstonePins;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.SignalGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SignalGetter.class)
public interface RedstonePinSignals {
    @ModifyReturnValue(method = "hasNeighborSignal", at = @At("RETURN"))
    private boolean hexical$pinNeighborSignal(boolean original, BlockPos position) {
        return original || this instanceof ServerLevel world && RedstonePins.power(world, position) >= 0;
    }

    @ModifyReturnValue(method = "getBestNeighborSignal", at = @At("RETURN"))
    private int hexical$pinSignalStrength(int original, BlockPos position) {
        if (this instanceof ServerLevel world) {
            var pin = RedstonePins.power(world, position);
            if (pin >= 0) return pin;
        }
        return original;
    }
}
