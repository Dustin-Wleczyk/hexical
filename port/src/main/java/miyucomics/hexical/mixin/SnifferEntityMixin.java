package miyucomics.hexical.mixin;

import miyucomics.hexical.feature.periwinkle.Periwinkle;
import miyucomics.hexical.feature.periwinkle.SnifferEntityMinterface;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.animal.sniffer.SnifferAi;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Sniffer.class)
abstract class SnifferEntityMixin implements SnifferEntityMinterface {
    @Unique private boolean hexical$diggingPeriwinkle;

    @Override public boolean hexical$isDiggingPeriwinkle() { return hexical$diggingPeriwinkle; }

    @Override
    public void hexical$digPeriwinkle(ServerLevel level) {
        Sniffer sniffer = (Sniffer) (Object) this;
        var brain = sniffer.getBrain();
        brain.stopAll(level, sniffer);
        hexical$diggingPeriwinkle = true;
        brain.setMemory(MemoryModuleType.SNIFFER_DIGGING, true);
        brain.eraseMemory(MemoryModuleType.SNIFF_COOLDOWN);
        brain.eraseMemory(MemoryModuleType.DIG_COOLDOWN);
        brain.eraseMemory(MemoryModuleType.WALK_TARGET);
        brain.eraseMemory(MemoryModuleType.SNIFFER_SNIFFING_TARGET);
        brain.eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        SnifferAi.updateActivity(sniffer);
        sniffer.transitionTo(Sniffer.State.DIGGING);
    }

    @Inject(method = {"canDig()Z", "canSniff()Z"}, at = @At("HEAD"), cancellable = true)
    private void hexical$allowMagicalDigging(CallbackInfoReturnable<Boolean> result) {
        if (hexical$diggingPeriwinkle) result.setReturnValue(true);
    }

    @ModifyArg(method = "dropSeed", index = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/animal/sniffer/Sniffer;dropFromGiftLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/resources/ResourceKey;Ljava/util/function/BiConsumer;)Z"))
    private ResourceKey<LootTable> hexical$chooseDigLoot(ResourceKey<LootTable> original) {
        if (!hexical$diggingPeriwinkle) return original;
        hexical$diggingPeriwinkle = false;
        return Periwinkle.SNIFFER_LOOT;
    }
}
