package miyucomics.hexical.mixin;

import at.petrak.hexcasting.api.casting.eval.CastResult;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation;
import at.petrak.hexcasting.api.casting.iota.PatternIota;
import miyucomics.hexical.feature.driver_dot.DriverDots;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PatternIota.class, remap = false)
abstract class DriverDotPatterns {
    @Inject(method = "lookupAndOperate", at = @At(value = "NEW",
        target = "at/petrak/hexcasting/api/casting/mishaps/MishapInvalidPattern"), cancellable = true)
    private void hexical$catchUnrecognized(CastingVM vm, SpellContinuation next, boolean inParens,
            CallbackInfoReturnable<CastResult> result) {
        var replacement = DriverDots.unrecognizedPattern(vm, (PatternIota) (Object) this, next);
        if (replacement != null) result.setReturnValue(replacement);
    }
}
