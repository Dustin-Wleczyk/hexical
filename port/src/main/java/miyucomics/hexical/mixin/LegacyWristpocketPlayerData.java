package miyucomics.hexical.mixin;

import miyucomics.hexical.feature.wristpocket.Wristpocket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class LegacyWristpocketPlayerData {
    @Unique private CompoundTag hexical$unreadWristpocket;

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void hexical$readWristpocket(ValueInput input, CallbackInfo callback) {
        var old = input.read("wristpocket", CompoundTag.CODEC).orElse(null);
        hexical$unreadWristpocket = old != null && !Wristpocket.INSTANCE.importLegacy((ServerPlayer) (Object) this, old)
                ? old : null;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void hexical$preserveWristpocket(ValueOutput output, CallbackInfo callback) {
        if (hexical$unreadWristpocket != null) {
            output.store("wristpocket", CompoundTag.CODEC, hexical$unreadWristpocket);
        }
    }
}
