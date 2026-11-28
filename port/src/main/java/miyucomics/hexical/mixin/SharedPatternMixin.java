package miyucomics.hexical.mixin;

import at.petrak.hexcasting.api.HexRegistries;
import at.petrak.hexcasting.api.casting.ActionRegistryEntry;
import at.petrak.hexcasting.api.casting.PatternShapeMatch;
import at.petrak.hexcasting.api.casting.eval.env.CircleCastEnv;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.iota.PatternIota;
import at.petrak.hexcasting.api.casting.iota.Vec3Iota;
import at.petrak.hexcasting.api.casting.CastingRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PatternIota.class)
abstract class SharedPatternMixin {
    private static final ResourceKey<ActionRegistryEntry> ABSORB_ARM =
            ResourceKey.create(HexRegistries.ACTION, Identifier.parse("hexical:absorb_arm"));
    private static final ResourceKey<ActionRegistryEntry> ENCHANTMENT_COMPATIBILITY =
            ResourceKey.create(HexRegistries.ACTION, Identifier.parse("hexpose:enchantment_compatibility"));
    private static final ResourceKey<ActionRegistryEntry> HEX_GUMMY =
            ResourceKey.create(HexRegistries.ACTION, Identifier.parse("hexical:conjure_gummy"));
    private static final ResourceKey<ActionRegistryEntry> TASTY_TREAT =
            ResourceKey.create(HexRegistries.ACTION, Identifier.parse("hexgloop:conjure_tasty_treat"));

    @ModifyVariable(method = "lookupAndOperate", at = @At("STORE"), ordinal = 0)
    private PatternShapeMatch hexical$resolveSharedPattern(PatternShapeMatch lookup, CastingVM vm) {
        if (!(lookup instanceof PatternShapeMatch.Normal normal)) return lookup;
        if (normal.key.equals(HEX_GUMMY) && CastingRegistries.active().actions().get().get(TASTY_TREAT).isPresent()) {
            return new PatternShapeMatch.Normal(TASTY_TREAT);
        }
        if (!(normal.key.equals(ABSORB_ARM) || normal.key.equals(ENCHANTMENT_COMPATIBILITY))
                || CastingRegistries.active().actions().get().get(ENCHANTMENT_COMPATIBILITY).isEmpty()) {
            return lookup;
        }

        // Absorb Arm accepts a position in a circle. Compatibility takes an enchantment on top.
        var stack = vm.getImage().getStack();
        return new PatternShapeMatch.Normal(vm.getEnv() instanceof CircleCastEnv
                && !stack.isEmpty() && stack.getLast() instanceof Vec3Iota
                ? ABSORB_ARM : ENCHANTMENT_COMPATIBILITY);
    }
}
