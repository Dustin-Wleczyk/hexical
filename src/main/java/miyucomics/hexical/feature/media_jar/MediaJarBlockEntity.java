package miyucomics.hexical.feature.media_jar;

import at.petrak.hexcasting.api.addldata.ADMediaHolder;
import com.mojang.serialization.Dynamic;
import miyucomics.hexical.feature.transmuting.TransmutingHelper;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class MediaJarBlockEntity extends BlockEntity implements Container, ADMediaHolder {
    private static final int ORIGINAL_DATA_VERSION = 3465;
    private long media;
    private ItemStack held = ItemStack.EMPTY;
    private CompoundTag unreadableHeld;

    public MediaJarBlockEntity(BlockPos pos, BlockState state) { super(MediaJarBlock.ENTITY.get(), pos, state); }
    @Override public boolean canRecharge() { return true; }
    @Override public boolean canProvide() { return true; }
    @Override public boolean canConstructBattery() { return true; }
    @Override public int getConsumptionPriority() { return 10000; }
    @Override public long getMedia() { return media; }
    @Override public long getMaxMedia() { return MediaJarBlock.MAX_CAPACITY; }

    @Override
    public void setMedia(long media) {
        long clamped = Math.clamp(media, 0, getMaxMedia());
        if (clamped != this.media) {
            this.media = clamped;
            updated();
        }
    }

    private void updated() {
        setChanged();
        if (level instanceof ServerLevel server) {
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    TransmutingHelper.Result process(ServerLevel server, ItemStack stack) {
        var result = TransmutingHelper.transmuteItem(server, stack, media,
            amount -> insertMedia(amount, false), amount -> withdrawMedia(amount, false));
        MediaJarBlock.playSound(server, worldPosition, result.kind());
        return result;
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        media = Math.clamp(in.getLongOr("media", 0), 0, getMaxMedia());
        held = ItemStack.EMPTY;
        unreadableHeld = in.read("legacyHeldStack", CompoundTag.CODEC).orElse(null);
        var source = in.read("heldStack", CompoundTag.CODEC).orElse(null);
        if (source == null || source.isEmpty() || source.getStringOr("id", "").equals("minecraft:air")) return;
        Tag data = source;
        if (source.contains("Count") || source.contains("tag")) {
            // The item DataFixer cannot see this slot inside Hexical's original block data.
            data = DataFixers.getDataFixer().update(References.ITEM_STACK, new Dynamic<Tag>(NbtOps.INSTANCE, source),
                ORIGINAL_DATA_VERSION, SharedConstants.getCurrentVersion().dataVersion().version()).getValue();
        }
        held = ItemStack.CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, in.lookup()), data).result().orElse(ItemStack.EMPTY);
        if (held.isEmpty() && unreadableHeld == null) unreadableHeld = source;
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putLong("media", media);
        if (!held.isEmpty()) out.store("heldStack", ItemStack.CODEC, held);
        if (unreadableHeld != null) out.store("legacyHeldStack", CompoundTag.CODEC, unreadableHeld);
    }

    void preserveUnreadableItem(ItemStack jar) {
        if (unreadableHeld == null) return;
        var data = new CompoundTag();
        data.put("legacyHeldStack", unreadableHeld.copy());
        jar.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(getType(), data));
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Override public int getContainerSize() { return 1; }
    @Override public int getMaxStackSize() { return 1; }
    @Override public boolean stillValid(Player player) { return false; }
    @Override public ItemStack getItem(int slot) { return slot == 0 ? held : ItemStack.EMPTY; }
    @Override public boolean isEmpty() { return held.isEmpty(); }

    @Override public ItemStack removeItem(int slot, int amount) {
        var taken = getItem(slot).split(amount);
        if (!taken.isEmpty()) updated();
        return taken;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot != 0) return ItemStack.EMPTY;
        var previous = held;
        held = ItemStack.EMPTY;
        return previous;
    }

    @Override public void setItem(int slot, ItemStack stack) {
        if (slot != 0 || !(level instanceof ServerLevel server)) return;
        var result = process(server, stack);
        if (result.output().isEmpty()) {
            held = stack;
        } else {
            held = result.output().getFirst();
            var position = Vec3.atCenterOf(worldPosition.below());
            if (!stack.isEmpty()) eject(server, position, stack);
            for (var output : result.output().subList(1, result.output().size())) eject(server, position, output);
        }
        updated();
    }

    private static void eject(ServerLevel server, Vec3 position, ItemStack stack) {
        server.addFreshEntity(new ItemEntity(server, position.x, position.y, position.z, stack, 0, 0, 0));
    }

    @Override public void clearContent() {
        held = ItemStack.EMPTY;
        updated();
    }
}
