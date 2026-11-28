package miyucomics.hexical.feature.curio;

import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.Vec3Iota;
import java.util.List;
import java.util.function.Supplier;
import miyucomics.hexical.HexicalMain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

public final class CompassCurio extends CurioItem {
    private static final String KEY = "needle";
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
        DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, HexicalMain.MOD_ID);
    private static final Supplier<DataComponentType<BlockPos>> NEEDLE = COMPONENTS.register(KEY, () ->
        DataComponentType.<BlockPos>builder().persistent(BlockPos.CODEC).networkSynchronized(
            StreamCodec.composite(ByteBufCodecs.INT, BlockPos::getX, ByteBufCodecs.INT, BlockPos::getY,
                ByteBufCodecs.INT, BlockPos::getZ, BlockPos::new)
        ).build());

    CompassCurio(Properties properties) {
        super(properties);
    }

    static void register(IEventBus bus) {
        COMPONENTS.register(bus);
    }

    @Override
    public void onCharmCast(ServerPlayer player, ItemStack stack, InteractionHand hand, List<Iota> result) {
        if (result.isEmpty() || !(result.getLast() instanceof Vec3Iota point)) {
            stack.remove(NEEDLE.get());
        } else {
            var vector = point.getVec3();
            stack.set(NEEDLE.get(), new BlockPos((int) vector.x, (int) vector.y, (int) vector.z));
        }
        var legacy = stack.get(DataComponents.CUSTOM_DATA);
        if (legacy != null) {
            var tag = legacy.copyTag();
            if (tag.contains(KEY)) {
                tag.remove(KEY);
                if (tag.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
                else CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
            }
        }
    }

    public static @Nullable BlockPos needle(ItemStack stack) {
        if (!(stack.getItem() instanceof CompassCurio)) return null;
        var current = stack.get(NEEDLE.get());
        if (current != null) return current;
        var custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null) return null;
        var old = custom.copyTag().getIntArray(KEY).orElse(null);
        return old != null && old.length >= 3 ? new BlockPos(old[0], old[1], old[2]) : null;
    }
}
