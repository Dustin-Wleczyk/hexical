package miyucomics.hexical.mixin;

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.iota.GarbageIota;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.Vec3Iota;
import at.petrak.hexcasting.api.casting.mishaps.MishapBadOffhandItem;
import at.petrak.hexcasting.common.casting.actions.rw.OpRead;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import miyucomics.hexical.feature.curio.CompassCurio;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = OpRead.class, remap = false)
abstract class ReadCurioCompass {
    @WrapMethod(method = "execute")
    private List<Iota> hexical$readCompass(List<Iota> args, CastingEnvironment env, Operation<List<Iota>> original)
            throws Throwable {
        try {
            return original.call(args, env);
        } catch (Throwable failure) {
            if (!(failure instanceof MishapBadOffhandItem)) throw failure;
            var item = env.getHeldItemToOperateOn(stack -> CompassCurio.needle(stack) != null);
            if (item == null) throw failure;
            var needle = CompassCurio.needle(item.stack());
            var caster = env.getCastingEntity();
            return needle == null || caster == null ? List.of(new GarbageIota())
                : List.of(new Vec3Iota(Vec3.atLowerCornerOf(needle).subtract(caster.getEyePosition()).normalize()));
        }
    }
}
