package miyucomics.hexical.feature.hex_candle;

import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.api.block.HexBlockEntity;
import at.petrak.hexcasting.api.pigment.FrozenPigment;
import at.petrak.hexcasting.common.particles.ConjureParticleOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class HexCandleBlockEntity extends HexBlockEntity {
    private FrozenPigment pigment = FrozenPigment.DEFAULT.get();

    private HexCandleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    static HexCandleBlockEntity newCandle(BlockPos pos, BlockState state) {
        return new HexCandleBlockEntity(HexCandleBlock.CANDLE_ENTITY.get(), pos, state);
    }

    static HexCandleBlockEntity newCake(BlockPos pos, BlockState state) {
        return new HexCandleBlockEntity(HexCandleBlock.CAKE_ENTITY.get(), pos, state);
    }

    public FrozenPigment getPigment() { return pigment; }

    public void setPigment(FrozenPigment pigment) {
        this.pigment = pigment;
        sync();
    }

    @Override protected void loadModData(ValueInput input) {
        pigment = input.read("pigment", FrozenPigment.CODEC).orElseGet(FrozenPigment.DEFAULT);
    }

    @Override protected void saveModData(ValueOutput output) {
        output.store("pigment", FrozenPigment.CODEC, pigment);
    }

    static boolean applyPigment(ItemStack stack, Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof HexCandleBlockEntity candle)) return false;
        if (!level.isClientSide()) {
            var api = HexAPI.instance();
            candle.setPigment(api.findPigment(stack, player.getUUID()) != null
                ? new FrozenPigment(stack.copyWithCount(1), player.getUUID())
                : api.getPigment(player));
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return true;
    }

    static void emitParticles(Level level, BlockPos pos, Iterable<Vec3> offsets, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof HexCandleBlockEntity candle)) return;
        var color = candle.pigment.getColorProvider();
        for (var offset : offsets) {
            var point = Vec3.atLowerCornerOf(pos).add(offset);
            if (random.nextFloat() < 0.17F) {
                level.playLocalSound(point.x + 0.5, point.y + 0.5, point.z + 0.5, SoundEvents.CANDLE_AMBIENT,
                    SoundSource.BLOCKS, 1.0F + random.nextFloat(), random.nextFloat() * 0.7F + 0.3F, true);
            }
            level.addParticle(new ConjureParticleOptions(color.getColor(level.getGameTime(), point)),
                point.x, point.y, point.z, 0, random.nextFloat() * 0.02, 0);
        }
    }
}
