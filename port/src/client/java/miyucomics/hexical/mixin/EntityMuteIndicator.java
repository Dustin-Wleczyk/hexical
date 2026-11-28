package miyucomics.hexical.mixin;

import at.petrak.hexcasting.common.lib.HexAttributes;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import miyucomics.hexical.feature.mute.Mute;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityMuteIndicator {
    private static final Identifier ICON = Identifier.parse("hexical:textures/misc/muted.png");
    private static final ContextKey<Float> HEIGHT = new ContextKey<>(Identifier.parse("hexical:mute_indicator_height"));

    @ModifyReturnValue(method = "extractEntity", at = @At("RETURN"))
    private EntityRenderState hexical$extractMuteMarker(EntityRenderState state, Entity entity, float partialTick) {
        var player = Minecraft.getInstance().player;
        Float height = player != null && player.getAttributeValue(HexAttributes.SCRY_SIGHT) > 0
                && state.distanceToCameraSq <= 4096 && Mute.isMagicallyMuted(entity)
                ? state.boundingBoxHeight + 0.5f + Mth.sin((entity.level().getGameTime() + partialTick) * 0.05f) * 0.05f
                : null;
        state.setRenderData(HEIGHT, height);
        return state;
    }

    @Inject(method = "submit", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            shift = At.Shift.AFTER))
    private void hexical$submitMuteMarker(EntityRenderState state, CameraRenderState camera, double x, double y, double z,
            PoseStack pose, SubmitNodeCollector collector, CallbackInfo ci) {
        Float height = state.getRenderData(HEIGHT);
        if (height == null) return;
        pose.pushPose();
        pose.translate(0.0, height, 0.0);
        pose.rotate(camera.orientation);
        pose.scale(0.5f, 0.5f, 0.5f);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(ICON), (transform, vertices) -> {
            vertex(transform, vertices, -0.5f, -0.5f, 1, 1);
            vertex(transform, vertices, -0.5f, 0.5f, 1, 0);
            vertex(transform, vertices, 0.5f, 0.5f, 0, 0);
            vertex(transform, vertices, 0.5f, -0.5f, 0, 1);
        });
        pose.popPose();
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer vertices, float x, float y, float u, float v) {
        vertices.addVertex(pose, x, y, 0).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0.0f, 1.0f, 0.0f);
    }
}
