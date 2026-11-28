package miyucomics.hexical.feature.genie_lamp

import at.petrak.hexcasting.common.items.magic.ItemMediaHolder
import at.petrak.hexcasting.common.lib.HexDataComponents
import net.minecraft.core.component.DataComponents
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemUseAnimation
import net.minecraft.world.level.Level

internal class LampItem(properties: Properties, private val arch: Boolean) :
    ItemMediaHolder(properties.stacksTo(1)) {
    override fun canProvideMedia(stack: ItemStack) = false
    override fun canRecharge(stack: ItemStack) = false

    override fun getMedia(stack: ItemStack) =
        (stack.get(HexDataComponents.MEDIA.get()) ?: oldMedia(stack, "media")).coerceIn(0, GenieLamps.LIMIT)

    override fun getMaxMedia(stack: ItemStack) =
        (stack.get(HexDataComponents.MEDIA_MAX.get()) ?: oldMedia(stack, "max_media")).coerceIn(0, GenieLamps.LIMIT)

    private fun oldMedia(stack: ItemStack, key: String) =
        stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getLongOr(key, 0) ?: 0

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)
        if (!player.isAlive || player.isSpectator || !GenieLamps.hasProgram(stack)) return InteractionResult.FAIL
        if (player is ServerPlayer && GenieLamps.program(stack, player.level()) == null) return InteractionResult.FAIL
        if (!arch) {
            if (player.isUsingItem) return InteractionResult.PASS
            player.startUsingItem(hand)
            if (player.useItem !== stack) return InteractionResult.FAIL
        }
        if (player is ServerPlayer) {
            if (arch && stack.has(GenieLamps.session.get())) GenieLamps.stop(stack, player, hand)
            else GenieLamps.start(stack, player)
        }
        return if (arch) InteractionResult.SUCCESS else InteractionResult.CONSUME
    }

    override fun getUseDuration(stack: ItemStack, entity: LivingEntity) = if (arch) 0 else Int.MAX_VALUE
    override fun getUseAnimation(stack: ItemStack) = if (arch) ItemUseAnimation.NONE else ItemUseAnimation.BOW

    override fun onUseTick(level: Level, living: LivingEntity, stack: ItemStack, remaining: Int) {
        if (!arch && living is ServerPlayer) GenieLamps.tick(stack, living, living.usedItemHand)
    }

    override fun releaseUsing(stack: ItemStack, level: Level, living: LivingEntity, remaining: Int): Boolean {
        if (!arch && living is ServerPlayer) GenieLamps.stop(stack, living, living.usedItemHand)
        return true
    }

    override fun onStopUsing(stack: ItemStack, living: LivingEntity, remaining: Int) {
        if (!arch && living is ServerPlayer) stack.remove(GenieLamps.session.get())
    }

    override fun inventoryTick(stack: ItemStack, level: ServerLevel, entity: Entity, slot: EquipmentSlot?) {
        if (entity !is ServerPlayer) return
        if (arch) GenieLamps.tick(stack, entity, InteractionHand.MAIN_HAND)
        else if (entity.useItem !== stack) stack.remove(GenieLamps.session.get())
    }

    override fun onEntityItemUpdate(stack: ItemStack, entity: ItemEntity): Boolean {
        if (!entity.level().isClientSide) stack.remove(GenieLamps.session.get())
        return false
    }
}
