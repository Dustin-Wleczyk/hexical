package miyucomics.hexical.mixin;

import miyucomics.hexical.feature.lesser_sentinel.LesserSentinels;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class LesserSentinelPlayerData {
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void hexical$readLesserSentinels(ValueInput input, CallbackInfo ci) {
        LesserSentinels.readLegacy((ServerPlayer) (Object) this, input);
    }
}
