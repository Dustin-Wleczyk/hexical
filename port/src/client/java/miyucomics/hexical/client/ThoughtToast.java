package miyucomics.hexical.client;

import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.toasting.ToastMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
final class ThoughtToast implements Toast {
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("toast/recipe");
    private final ToastMessage message;
    private Visibility visibility = Visibility.SHOW;

    private ThoughtToast(ToastMessage message) {
        this.message = message;
    }

    @SubscribeEvent
    static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(ToastMessage.TYPE, (packet, context) ->
            Minecraft.getInstance().gui.toastManager().addToast(new ThoughtToast(packet)));
    }

    @Override
    public Visibility getWantedVisibility() {
        return visibility;
    }

    @Override
    public void update(ToastManager manager, long visibleMs) {
        visibility = visibleMs >= 5_000 * manager.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long visibleMs) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND, 0, 0, width(), height());
        graphics.text(font, message.title(), 30, 7, -11534256, false);
        graphics.text(font, message.description(), 30, 18, -16777216, false);
        graphics.fakeItem(message.icon(), 8, 8);
    }
}
