package miyucomics.hexical.feature.periwinkle;

import at.petrak.hexcasting.common.lib.HexAttributes;
import miyucomics.hexical.HexicalMain;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class LeiItem extends Item {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HexicalMain.MOD_ID);
    public static final java.util.function.Supplier<LeiItem> ITEM = ITEMS.registerItem("lei", LeiItem::new);

    private LeiItem(Properties properties) {
        super(properties.stacksTo(1)
            .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
                .setEquipSound(Holder.direct(SoundEvents.AMETHYST_BLOCK_CHIME))
                .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, HexicalMain.id("lei")))
                .setAllowedEntities(EntityTypes.PLAYER).setEquipOnInteract(true).setDamageOnHurt(false).build())
            .component(DataComponents.ENCHANTABLE, new Enchantable(100))
            .attributes(ItemAttributeModifiers.builder().add(HexAttributes.GRID_ZOOM,
                new AttributeModifier(HexicalMain.id("lei.zoom"), 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                EquipmentSlotGroup.HEAD).build()));
    }

    public static void register(IEventBus bus) { ITEMS.register(bus); }
}
