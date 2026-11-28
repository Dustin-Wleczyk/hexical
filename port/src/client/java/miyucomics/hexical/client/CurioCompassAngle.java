package miyucomics.hexical.client;

import com.mojang.serialization.MapCodec;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.curio.CompassCurio;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.NeedleDirectionHelper;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
public final class CurioCompassAngle extends NeedleDirectionHelper implements RangeSelectItemModelProperty {
    private static final MapCodec<CurioCompassAngle> CODEC = MapCodec.unit(CurioCompassAngle::new);
    private final Wobbler target = newWobbler(0.8f);
    private final Wobbler idle = newWobbler(0.8f);
    private final RandomSource random = RandomSource.create();

    private CurioCompassAngle() {
        super(true);
    }

    @SubscribeEvent
    static void register(RegisterRangeSelectItemModelPropertyEvent event) {
        event.register(HexicalMain.id("curio_compass_angle"), CODEC);
    }

    @Override
    public MapCodec<CurioCompassAngle> type() {
        return CODEC;
    }

    @Override
    protected float calculate(ItemStack stack, ClientLevel level, int seed, ItemOwner owner) {
        var needle = CompassCurio.needle(stack);
        long tick = level.getGameTime();
        if (needle == null || needle.distToCenterSqr(owner.position()) < 1e-5) {
            if (idle.shouldUpdate(tick)) idle.update(tick, random.nextFloat());
            return Mth.positiveModulo(idle.rotation() + (seed * 1327217883) / 2.1474836E9f, 1f);
        }
        var delta = Vec3.atCenterOf(needle).subtract(owner.position());
        float angle = (float) (Math.atan2(delta.z, delta.x) / (Math.PI * 2));
        float facing = 0.75f - Mth.positiveModulo(owner.getVisualRotationYInDegrees() / 360f, 1f);
        if (owner.asLivingEntity() instanceof Player player && player.isLocalPlayer() && level.tickRateManager().runsNormally()) {
            if (target.shouldUpdate(tick)) target.update(tick, facing);
            facing = target.rotation();
        }
        return Mth.positiveModulo(angle + facing, 1f);
    }
}
