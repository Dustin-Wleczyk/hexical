package miyucomics.hexical.mixin;

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import miyucomics.hexical.feature.periwinkle.LeiItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CastingEnvironment.class, remap = false)
public abstract class LeiCastingEnvironmentMixin {
    @Shadow public abstract @Nullable LivingEntity getCastingEntity();

    @Inject(method = "isEnlightened", at = @At("HEAD"), cancellable = true)
    private void hexical$enlightenLeiWearer(CallbackInfoReturnable<Boolean> callback) {
        if (getCastingEntity() instanceof Player player && player.getItemBySlot(EquipmentSlot.HEAD).is(LeiItem.ITEM.get())) {
            callback.setReturnValue(true);
        }
    }
}
