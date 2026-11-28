package miyucomics.hexical.feature.pedestal;

import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.api.addldata.ADIotaHolder;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.iota.EntityIota;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.NullIota;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public final class PedestalBlockEntity extends BlockEntity implements Container, ADIotaHolder {
    private UUID displayId = UUID.randomUUID();
    private UUID anchorId = UUID.randomUUID();
    private ItemStack stored = ItemStack.EMPTY;
    private ItemStack previous = ItemStack.EMPTY;
    private DisplayedItem displayed;
    private final boolean carpeted;

    public PedestalBlockEntity(BlockPos pos, BlockState state) {
        super(((PedestalBlock) state.getBlock()).carpeted() ? PedestalBlock.CARPET_ENTITY.get() : PedestalBlock.ENTITY.get(), pos, state);
        carpeted = ((PedestalBlock) state.getBlock()).carpeted();
    }

    public ItemStack held() {
        if (displayed == null) return stored;
        if (!displayed.isRemoved()) return displayed.getItem();
        return displayed.getRemovalReason().shouldDestroy() ? ItemStack.EMPTY : stored;
    }

    public UUID displayId() { return displayId; }
    public UUID anchorId() { return anchorId; }

    public void interact(ServerLevel level, Player player, InteractionHand hand) {
        ItemStack item = player.getItemInHand(hand);
        ItemStack held = held();
        if (transfer(held, item)) {
            updateDisplay(level);
        } else {
            setItem(0, item);
            player.setItemInHand(hand, held);
        }
    }

    private static boolean transfer(ItemStack held, ItemStack source) {
        if (held.isEmpty() || source.isEmpty() || !ItemStack.isSameItemSameComponents(held, source)) return false;
        int moved = Math.min(held.getMaxStackSize() - held.getCount(), source.getCount());
        if (moved <= 0) return false;
        held.grow(moved);
        source.shrink(moved);
        return true;
    }

    public void tick(ServerLevel level) {
        updateDisplay(level);
        for (var entity : level.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition).deflate(0.1),
                candidate -> candidate.isAlive() && !candidate.hasPickUpDelay() && candidate != displayed)) {
            ItemStack held = held();
            if (held.isEmpty()) {
                displayId = entity.getUUID();
                ItemStack item = entity.getItem();
                entity.discard();
                setItem(0, item);
            } else if (transfer(held, entity.getItem()) && entity.getItem().isEmpty()) {
                entity.discard();
            }
        }
        updateDisplay(level);
    }

    private Vec3 displayPosition() {
        var dir = getBlockState().getValue(BlockStateProperties.FACING);
        return Vec3.atCenterOf(worldPosition).add(dir.getUnitVec3().scale(PedestalBlock.DISPLAY_HEIGHT));
    }

    private void updateDisplay(ServerLevel level) {
        stored = held();
        if (stored.isEmpty()) {
            removeDisplay();
        } else if (displayed == null || displayed.isRemoved()) {
            Entity other = level.getEntity(displayId);
            if (other != null && !other.isRemoved()) displayId = UUID.randomUUID();
            var entity = new DisplayedItem(level, displayPosition(), stored);
            entity.setUUID(displayId);
            if (level.addFreshEntity(entity)) displayed = entity;
        }
        if (!ItemStack.matches(previous, stored)) {
            previous = stored.copy();
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    public CastingImage modifyImage(CastingImage image) {
        Iota value = readIota();
        if (value == null) return image;
        if (image.getParenCount() > 0) return image.withNewParenthesized(value, false);
        return image.copy(image.getStack().appended(value), image.getParenCount(), image.getParenthesized(),
                image.getEscapeNext(), image.getSimulateNext(), image.getOpsConsumed(), image.getComponents());
    }

    @Override
    public @Nullable Iota readIota() {
        if (!carpeted) {
            var holder = HexAPI.instance().findIotaHolder(held());
            return holder == null ? null : holder.readIota();
        }
        if (displayed != null && displayed.isAlive()) return new EntityIota(displayed);
        if (level instanceof ServerLevel server) {
            var entities = server.getEntities((Entity) null, new AABB(worldPosition.above()),
                    entity -> !entity.isRemoved() && !entity.isSpectator());
            if (!entities.isEmpty()) return new EntityIota(entities.getFirst());
        }
        return new NullIota();
    }

    @Override
    public boolean writeable() {
        var holder = HexAPI.instance().findIotaHolder(held());
        return !carpeted && holder != null && holder.writeable();
    }

    @Override
    public boolean writeIota(@Nullable Iota iota, boolean simulate) {
        var holder = HexAPI.instance().findIotaHolder(held());
        if (carpeted || holder == null || !holder.writeIota(iota, simulate)) return false;
        if (!simulate && level instanceof ServerLevel server) updateDisplay(server);
        return true;
    }

    @Override public int getContainerSize() { return 1; }
    @Override public boolean isEmpty() { return held().isEmpty(); }
    @Override public boolean stillValid(Player player) { return false; }
    @Override public ItemStack getItem(int slot) { return slot == 0 ? held() : ItemStack.EMPTY; }

    @Override
    public ItemStack removeItem(int slot, int count) {
        if (slot != 0) return ItemStack.EMPTY;
        var stack = held().split(count);
        if (level instanceof ServerLevel server) updateDisplay(server);
        return stack;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot != 0) return ItemStack.EMPTY;
        var stack = held();
        setItem(0, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot != 0) return;
        stored = stack;
        if (stack.isEmpty() || (displayed != null && displayed.isRemoved())) removeDisplay();
        else if (displayed != null) displayed.setItem(stack);
        if (level instanceof ServerLevel server) updateDisplay(server);
    }

    @Override public void clearContent() { setItem(0, ItemStack.EMPTY); }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        var stack = held();
        removeDisplay();
        stored = ItemStack.EMPTY;
        if (!stack.isEmpty() && level instanceof ServerLevel server) Block.popResource(server, pos, stack);
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public void setRemoved() {
        stored = held();
        removeDisplay();
        super.setRemoved();
    }

    private void removeDisplay() {
        if (displayed != null && !displayed.isRemoved()) displayed.discard();
        displayed = null;
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("stack", ItemStack.OPTIONAL_CODEC, held());
        out.store("display_uuid", UUIDUtil.CODEC, displayId);
        out.store("arm_uuid", UUIDUtil.CODEC, anchorId);
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        stored = in.read("stack", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        displayId = in.read("display_uuid", UUIDUtil.CODEC).orElse(displayId);
        anchorId = in.read("arm_uuid", UUIDUtil.CODEC).orElse(anchorId);
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }

    private static final class DisplayedItem extends ItemEntity {
        private final Vec3 anchor;

        DisplayedItem(ServerLevel level, Vec3 anchor, ItemStack stack) {
            super(level, anchor.x, anchor.y, anchor.z, stack, 0, 0, 0);
            this.anchor = anchor;
            setNoGravity(true);
            setNeverPickUp();
            setUnlimitedLifetime();
            setPermanentlyInvulnerable(true);
            setInvisible(true);
        }

        @Override public boolean shouldBeSaved() { return false; }
        @Override protected AABB makeBoundingBox(Vec3 center) { return AABB.ofSize(center, 0.5, 0.5, 0.5); }

        @Override public void tick() {
            if (getItem().isEmpty()) discard();
            else {
                setDeltaMovement(Vec3.ZERO);
                setPos(anchor);
            }
        }
    }
}
