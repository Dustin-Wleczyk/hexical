package miyucomics.hexical.mixin;

import at.petrak.hexcasting.api.casting.eval.CastResult;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation;
import at.petrak.hexcasting.api.casting.iota.Iota;
import miyucomics.hexical.feature.driver_dot.DriverDots;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Iota.class, remap = false)
abstract class DriverDotValues {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private void hexical$catchUnescaped(CastingVM vm, ServerLevel world, SpellContinuation next,
            CallbackInfoReturnable<CastResult> result) {
        var replacement = DriverDots.unrecognizedValue(vm, (Iota) (Object) this, next);
        if (replacement != null) result.setReturnValue(replacement);
    }
}
