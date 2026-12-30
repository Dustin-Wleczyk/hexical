package miyucomics.hexical.mixin;

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment.HeldItemInfo;
import at.petrak.hexcasting.api.casting.eval.env.CircleCastEnv;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import miyucomics.hexical.feature.pedestal.AbsorbArm;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

@Mixin(value = CircleCastEnv.class, remap = false)
public abstract class PedestalArmMixin {
    @ModifyReturnValue(method = "getPrimaryStacks", at = @At("RETURN"))
    private List<HeldItemInfo> hexical$includePedestalStack(List<HeldItemInfo> primary) {
        var pedestal = AbsorbArm.bound((CircleCastEnv) (Object) this);
        if (pedestal == null) return primary;
        var stacks = new ArrayList<>(primary);
        stacks.add(new HeldItemInfo(pedestal.held(), InteractionHand.OFF_HAND));
        return stacks;
    }

    @Inject(method = "replaceItem", at = @At("HEAD"), cancellable = true)
    private void hexical$replacePedestalStack(Predicate<ItemStack> matches, ItemStack replacement, InteractionHand hand,
                                             CallbackInfoReturnable<Boolean> result) {
        if (hand != null && hand != InteractionHand.OFF_HAND) return;
        var pedestal = AbsorbArm.bound((CircleCastEnv) (Object) this);
        if (pedestal != null && matches.test(pedestal.held())) {
            pedestal.setItem(0, replacement);
            result.setReturnValue(true);
        }
    }
}
