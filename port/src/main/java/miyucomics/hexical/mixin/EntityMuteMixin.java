package miyucomics.hexical.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import miyucomics.hexical.feature.mute.Mute;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
abstract class EntityMuteMixin {
    @Shadow @Final private static EntityDataAccessor<Boolean> DATA_SILENT;

    @ModifyReturnValue(method = "isSilent", at = @At("RETURN"))
    private boolean hexical$includeMagicalMute(boolean silent) {
        return silent || Mute.isMagicallyMuted((Entity) (Object) this);
    }

    @WrapOperation(method = "saveWithoutId", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isSilent()Z"))
    private boolean hexical$saveVanillaSilence(Entity entity, Operation<Boolean> original) {
        // The synchronized curse is saved separately as an attachment.
        return entity.getEntityData().get(DATA_SILENT);
    }
}
