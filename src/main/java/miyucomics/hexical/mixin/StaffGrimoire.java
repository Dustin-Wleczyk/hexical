package miyucomics.hexical.mixin;

import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.iota.Iota;
import miyucomics.hexical.feature.grimoire.Grimoire;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.List;

@Mixin(CastingVM.class)
abstract class StaffGrimoire {
    @ModifyArg(method = "queueExecuteAndWrapIota", at = @At(value = "INVOKE",
            target = "Lat/petrak/hexcasting/api/casting/eval/vm/CastingVM;queueExecuteAndWrapIotas(Ljava/util/List;Lnet/minecraft/server/level/ServerLevel;)Lat/petrak/hexcasting/api/casting/eval/ExecutionClientView;"), index = 0)
    private List<Iota> hexical$expandGrimoire(List<Iota> input) {
        return Grimoire.expand((CastingVM) (Object) this, input);
    }
}
