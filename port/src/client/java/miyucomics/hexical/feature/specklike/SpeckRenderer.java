package miyucomics.hexical.feature.specklike;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = "hexical", value = Dist.CLIENT)
public final class SpeckRenderer extends EntityRenderer<Speck, SpeckRenderer.State> {
    private final Font font;

    private SpeckRenderer(EntityRendererProvider.Context context) {
        super(context);
        font = context.getFont();
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Specks.INSTANCE.getType().get(), SpeckRenderer::new);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected boolean affectedByCulling(Speck entity) {
        return false;
    }

    @Override
    public void extractRenderState(Speck entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.text = entity.getText();
        state.yaw = entity.getYRot(partialTick);
        state.pitch = entity.getXRot(partialTick);
        state.roll = entity.getRoll();
        state.size = entity.getSize();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.0, 0.375, 0.0);
        pose.rotateDegrees(Axis.YP, -state.yaw);
        pose.rotateDegrees(Axis.XP, state.pitch);
        pose.rotateDegrees(Axis.ZP, state.roll);
        float scale = state.size * 0.02f;
        pose.scale(scale, -scale, scale);
        var sequence = state.text.getVisualOrderText();
        collector.submitText(pose, -font.width(sequence) / 2.0f, 0.0f, sequence, true, Font.DisplayMode.NORMAL,
                LightCoordsUtil.FULL_BRIGHT, 0xFFFFFFFF, 0, 0);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    static final class State extends EntityRenderState {
        private Component text = Component.empty();
        private float yaw;
        private float pitch;
        private float roll;
        private float size;
    }
}
