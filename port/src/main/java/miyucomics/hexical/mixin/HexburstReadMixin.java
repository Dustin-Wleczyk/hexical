package miyucomics.hexical.mixin;

import at.petrak.hexcasting.api.casting.RenderedSpell;
import at.petrak.hexcasting.api.casting.castables.Action;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.eval.IOperationResult;
import at.petrak.hexcasting.api.casting.eval.sideeffects.OperatorSideEffect;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.iota.PatternIota;
import at.petrak.hexcasting.common.casting.actions.escaping.OpReadIntoParens;
import at.petrak.hexcasting.common.casting.actions.rw.OpRead;
import at.petrak.hexcasting.forge.cap.HexCapabilities;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import miyucomics.hexical.feature.confection.HexburstItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = PatternIota.class, remap = false)
abstract class HexburstReadMixin {
    @WrapOperation(method = "lookupAndOperate",
            at = @At(value = "INVOKE", target = "Lat/petrak/hexcasting/api/casting/eval/IOperationResult;getSideEffects()Ljava/util/List;"))
    private List<OperatorSideEffect> hexical$consumeReadHexburst(IOperationResult result,
            Operation<List<OperatorSideEffect>> original, @Local(argsOnly = true) CastingVM vm, @Local Action action) {
        var existing = original.call(result);
        if (action != OpRead.INSTANCE && action != OpReadIntoParens.INSTANCE) return existing;

        // Select the same readable hand as the native operation. The VM drops the effect during simulation.
        var held = vm.getEnv().getHeldItemToOperateOn(stack -> {
            var source = stack.getCapability(HexCapabilities.Item.IOTA);
            return source != null && (source.readIota() != null || source.emptyIota() != null);
        });
        if (held == null || !(held.stack().getItem() instanceof HexburstItem)) return existing;

        var effects = new ArrayList<>(existing);
        effects.add(new OperatorSideEffect.AttemptSpell(new RenderedSpell() {
            @Override
            public void cast(CastingEnvironment env) {
                held.stack().shrink(1);
            }

            @Override
            public CastingImage cast(CastingEnvironment env, CastingImage image) {
                cast(env);
                return null;
            }
        }, false, false));
        return effects;
    }
}
