package miyucomics.hexical.mixin;

import miyucomics.hexical.feature.pedestal.PedestalBlockEntity;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class PedestalItemRender {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
            at = @At("RETURN"))
    private void hexical$hidePedestalProjection(ItemEntity item, ItemEntityRenderState state, float tickDelta, CallbackInfo info) {
        if (!item.isInvisible() || !item.isNoGravity()) return;
        var position = item.blockPosition();
        for (var direction : Direction.values()) {
            if (item.level().getBlockEntity(position.relative(direction)) instanceof PedestalBlockEntity pedestal
                    && pedestal.displayId().equals(item.getUUID())) {
                state.item.clear();
                return;
            }
        }
    }
}
