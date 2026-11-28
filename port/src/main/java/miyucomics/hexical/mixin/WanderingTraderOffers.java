package miyucomics.hexical.mixin;

import miyucomics.hexical.feature.genie_lamp.GenieLamps;
import miyucomics.hexical.feature.plushies.Plushies;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WanderingTrader.class)
abstract class WanderingTraderOffers {
    @Inject(method = "updateTrades", at = @At("RETURN"))
    private void hexical$appendOffers(ServerLevel server, CallbackInfo info) {
        var trader = (WanderingTrader) (Object) this;
        var offers = trader.getOffers();
        var random = trader.getRandom();
        Plushies.appendOffer(offers, random);
        GenieLamps.appendOffers(offers, random);
    }
}
