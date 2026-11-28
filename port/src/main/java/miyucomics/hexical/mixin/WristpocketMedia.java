package miyucomics.hexical.mixin;

import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.api.addldata.ADMediaHolder;
import at.petrak.hexcasting.api.utils.MediaHelper;
import at.petrak.hexcasting.common.lib.HexItems;
import java.util.ArrayList;
import java.util.List;
import miyucomics.hexical.feature.wristpocket.Wristpocket;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MediaHelper.class)
abstract class WristpocketMedia {
    @Inject(method = "scanPlayerForMediaStuff", at = @At("RETURN"), cancellable = true)
    private static void hexical$useWristpocketPhial(ServerPlayer player, CallbackInfoReturnable<List<ADMediaHolder>> ci) {
        var phial = Wristpocket.INSTANCE.stored(player);
        if (!phial.is(HexItems.BATTERY.get())) return;
        var holder = HexAPI.instance().findMediaHolder(phial);
        if (holder == null || !holder.canProvide()) return;
        var sources = new ArrayList<>(ci.getReturnValue());
        sources.addFirst(holder);
        ci.setReturnValue(sources);
    }
}
