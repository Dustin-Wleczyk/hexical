package miyucomics.hexical.mixin;

import at.petrak.hexcasting.client.gui.GuiSpellcasting;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import miyucomics.hexical.feature.carpet.CastingCarpet;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiSpellcasting.class)
public class GuiSpellcastingMixin {
    @Unique private long hexical$lastCarpetUpdate = Util.getMillis();
    @Unique private double hexical$carpetZoom;

    @WrapOperation(method = "hexSize", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/player/LocalPlayer;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double hexical$adjustGridZoom(LocalPlayer player, Holder<Attribute> attribute, Operation<Double> original) {
        long now = Util.getMillis();
        double step = (now - hexical$lastCarpetUpdate) / 500.0;
        hexical$lastCarpetUpdate = now;
        boolean onCarpet = player.getInBlockState().is(CastingCarpet.BLOCK.get());
        hexical$carpetZoom = Mth.clamp(hexical$carpetZoom + (onCarpet ? step : -step), 0, 0.35);
        return original.call(player, attribute) + hexical$carpetZoom;
    }
}
