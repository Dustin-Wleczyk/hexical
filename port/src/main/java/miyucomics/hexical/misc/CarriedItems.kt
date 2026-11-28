package miyucomics.hexical.misc

import miyucomics.hexical.feature.wristpocket.Wristpocket
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.EquipmentSlot

private val armorSlots = listOf(EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD)

internal fun carriedItems(player: ServerPlayer) =
    sequenceOf(player.offhandItem) + player.inventory.nonEquipmentItems.asSequence() +
        armorSlots.asSequence().map(player::getItemBySlot) + sequenceOf(Wristpocket.stored(player)) +
        (0 until player.enderChestInventory.containerSize).asSequence().map(player.enderChestInventory::getItem)
