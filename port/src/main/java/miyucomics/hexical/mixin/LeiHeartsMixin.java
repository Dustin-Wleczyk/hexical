package miyucomics.hexical.mixin;

import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.periwinkle.LeiItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class LeiHeartsMixin {
    private static final Identifier HEXICAL_UI = HexicalMain.id("textures/gui/hexical_ui.png");

    @Inject(method = "extractHeart", at = @At("HEAD"), cancellable = true)
    private void hexical$drawLeiHeart(GuiGraphicsExtractor graphics, Hud.HeartType type, int x, int y,
                                      boolean hardcore, boolean blinks, boolean half, CallbackInfo callback) {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.getItemBySlot(EquipmentSlot.HEAD).is(LeiItem.ITEM.get())) return;
        if (type != Hud.HeartType.NORMAL && type != Hud.HeartType.CONTAINER) return;
        int textureX = type == Hud.HeartType.CONTAINER ? 18 : half ? 9 : 0;
        graphics.blit(RenderPipelines.GUI_TEXTURED, HEXICAL_UI, x, y, textureX, 0, 9, 9, 256, 256);
        callback.cancel();
    }
}
