package miyucomics.hexical.feature.autograph;

import at.petrak.hexcasting.api.pigment.FrozenPigment;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import net.minecraft.world.item.ItemStack;

public record Autograph(String name, FrozenPigment pigment) {
    public static final Codec<Autograph> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("name").forGetter(Autograph::name),
        FrozenPigment.CODEC.fieldOf("pigment").forGetter(Autograph::pigment)
    ).apply(instance, Autograph::new));

    @Override
    public boolean equals(Object other) {
        return other instanceof Autograph that && name.equals(that.name)
            && pigment.owner().equals(that.pigment.owner()) && ItemStack.matches(pigment.item(), that.pigment.item());
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, pigment.owner(), ItemStack.hashItemAndComponents(pigment.item()), pigment.item().getCount());
    }
}
