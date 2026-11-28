package miyucomics.hexical.mixin;

import miyucomics.hexical.client.HexicalVision;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class ShaderFrame {
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "update", at = @At("TAIL"))
    private void hexical$submitVision(DeltaTracker delta, CallbackInfo info) {
        var chain = HexicalVision.effect(minecraft);
        if (chain != null) {
            var requested = ((GameRenderer) (Object) this).getRequestedPostEffects();
            if (!requested.contains(chain)) requested.add(chain);
        }
    }
}
