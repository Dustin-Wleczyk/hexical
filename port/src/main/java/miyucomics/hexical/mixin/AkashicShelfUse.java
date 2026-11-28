package miyucomics.hexical.mixin;

import at.petrak.hexcasting.common.blocks.akashic.BlockAkashicBookshelf;
import at.petrak.hexcasting.common.blocks.akashic.BlockEntityAkashicBookshelf;
import at.petrak.hexcasting.common.items.storage.ItemScroll;
import miyucomics.hexical.feature.akashic_shelf.AkashicShelves;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockAkashicBookshelf.class)
abstract class AkashicShelfUse {
    @Inject(method = "useWithoutItem", at = @At("RETURN"))
    private void hexical$copyIota(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit, CallbackInfoReturnable<InteractionResult> result) {
        if (result.getReturnValue() == InteractionResult.PASS && player instanceof ServerPlayer owner
            && !owner.isDiscrete() && owner.getMainHandItem().isEmpty()
            && level.getBlockEntity(pos) instanceof BlockEntityAkashicBookshelf shelf) {
            AkashicShelves.copyToStaff(owner, shelf);
        }
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void hexical$ignoreEmptyKey(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> result) {
        if (stack.getItem() instanceof ItemScroll && level.getBlockEntity(pos) instanceof BlockEntityAkashicBookshelf shelf
            && shelf.getPattern() == null) {
            result.setReturnValue(InteractionResult.PASS);
        }
    }
}
