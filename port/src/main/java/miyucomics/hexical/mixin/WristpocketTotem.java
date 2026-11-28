package miyucomics.hexical.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import miyucomics.hexical.feature.wristpocket.Wristpocket;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class WristpocketTotem {
    @WrapOperation(method = "hurtServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;checkTotemDeathProtection(Lnet/minecraft/world/damagesource/DamageSource;)Z"))
    private boolean hexical$useWristpocketTotem(LivingEntity entity, DamageSource source, Operation<Boolean> fallback) {
        if (!(entity instanceof ServerPlayer player) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return fallback.call(entity, source);
        }
        var totem = Wristpocket.INSTANCE.stored(player);
        if (!totem.is(Items.TOTEM_OF_UNDYING)) return fallback.call(entity, source);
        var protection = totem.get(DataComponents.DEATH_PROTECTION);
        if (protection == null) return fallback.call(entity, source);

        Wristpocket.INSTANCE.clear(player);
        player.awardStat(Stats.ITEM_USED.get(Items.TOTEM_OF_UNDYING));
        CriteriaTriggers.USED_TOTEM.trigger(player, totem);
        totem.causeUseVibration(player, GameEvent.ITEM_INTERACT_FINISH);
        player.setHealth(1);
        protection.applyEffects(totem, player);
        player.level().broadcastEntityEvent(player, EntityEvent.PROTECTED_FROM_DEATH);
        return true;
    }
}
