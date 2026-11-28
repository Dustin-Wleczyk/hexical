package miyucomics.hexical.misc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public final class HexicalTrigger extends SimpleCriterionTrigger<HexicalTrigger.Condition> {
    @Override public Codec<Condition> codec() { return Condition.CODEC; }

    public void trigger(ServerPlayer player) {
        super.trigger(player, condition -> true);
    }

    public record Condition(Optional<Holder<LootItemCondition>> player) implements SimpleInstance {
        private static final Codec<Condition> CODEC = RecordCodecBuilder.create(builder ->
            builder.group(LootItemCondition.CODEC.optionalFieldOf("player").forGetter(Condition::player))
                .apply(builder, Condition::new));
    }
}
