package miyucomics.hexical.mixin;

import miyucomics.hexical.feature.periwinkle.SnifferEntityMinterface;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.entity.animal.sniffer.SnifferAi$Digging")
abstract class SnifferBrainMixin {
    @Inject(method = "canStillUse(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/animal/sniffer/Sniffer;J)Z",
        at = @At("HEAD"), cancellable = true)
    private void hexical$continueMagicalDigging(ServerLevel world, Sniffer sniffer, long time, CallbackInfoReturnable<Boolean> result) {
        if (((SnifferEntityMinterface) sniffer).hexical$isDiggingPeriwinkle()) result.setReturnValue(true);
    }

    @Inject(method = "stop(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/animal/sniffer/Sniffer;J)V",
        at = @At("HEAD"), cancellable = true)
    private void hexical$keepMagicalDigging(ServerLevel world, Sniffer sniffer, long time, CallbackInfo result) {
        if (((SnifferEntityMinterface) sniffer).hexical$isDiggingPeriwinkle()) {
            sniffer.getBrain().setMemoryWithExpiry(MemoryModuleType.SNIFF_COOLDOWN, Unit.INSTANCE, 9600);
            result.cancel();
        }
    }
}
