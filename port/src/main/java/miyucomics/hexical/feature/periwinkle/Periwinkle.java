package miyucomics.hexical.feature.periwinkle;

import miyucomics.hexical.HexicalMain;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.FlowerBedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Periwinkle {
    public static final ResourceKey<LootTable> SNIFFER_LOOT =
        ResourceKey.create(Registries.LOOT_TABLE, HexicalMain.id("gameplay/sniffer_periwinkle"));
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(HexicalMain.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HexicalMain.MOD_ID);
    public static final DeferredBlock<FlowerBedBlock> BLOCK = BLOCKS.registerBlock("periwinkle",
        properties -> new FlowerBedBlock(properties, 3), () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE).noCollision().sound(SoundType.PINK_PETALS).pushReaction(PushReaction.POPPED));

    static {
        ITEMS.registerSimpleBlockItem(BLOCK);
    }

    private Periwinkle() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }
}
