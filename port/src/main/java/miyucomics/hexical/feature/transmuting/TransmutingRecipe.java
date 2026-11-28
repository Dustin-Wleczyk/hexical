package miyucomics.hexical.feature.transmuting;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import miyucomics.hexical.HexicalMain;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import java.util.Optional;

import java.util.List;
import java.util.function.Function;

public record TransmutingRecipe(Ingredient input, long cost, List<ItemStackTemplate> output) implements Recipe<SingleRecipeInput> {
    private static final Codec<Holder<Item>> ITEM_FIELD = Item.CODEC.fieldOf("item").codec();
    private static final Codec<Ingredient> INPUT = Codec.withAlternative(Ingredient.CODEC, ITEM_FIELD.xmap(
        item -> Ingredient.of(HolderSet.direct(item)), ingredient -> ingredient.items().findFirst().orElseThrow()));
    private record LegacyStack(Holder<Item> item, int count, Optional<CompoundTag> nbt) {
        private static final Codec<LegacyStack> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Item.CODEC.fieldOf("item").forGetter(LegacyStack::item),
            Codec.intRange(1, 99).optionalFieldOf("count", 1).forGetter(LegacyStack::count),
            CompoundTag.CODEC.optionalFieldOf("nbt").forGetter(LegacyStack::nbt)
        ).apply(instance, LegacyStack::new));

        ItemStackTemplate stack() {
            var components = DataComponentPatch.builder();
            nbt.ifPresent(tag -> components.set(DataComponents.CUSTOM_DATA, CustomData.of(tag)));
            return new ItemStackTemplate(item, count, components.build());
        }

        static LegacyStack of(ItemStackTemplate stack) {
            var data = stack.components().getPatch(DataComponents.CUSTOM_DATA);
            return new LegacyStack(stack.item(), stack.count(), data == null ? Optional.empty() : Optional.of(data.copyTag()));
        }
    }

    private static final Codec<ItemStackTemplate> STACK = Codec.withAlternative(ItemStackTemplate.CODEC,
        Codec.withAlternative(LegacyStack.CODEC.xmap(LegacyStack::stack, LegacyStack::of),
            Item.CODEC.xmap(ItemStackTemplate::new, ItemStackTemplate::item)));
    private static final Codec<List<ItemStackTemplate>> OUTPUT = Codec.either(STACK.listOf(1, 256), STACK).xmap(
        either -> either.map(Function.identity(), List::of), Either::left);

    public static final MapCodec<TransmutingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        INPUT.fieldOf("input").forGetter(TransmutingRecipe::input),
        Codec.LONG.optionalFieldOf("cost", 0L).forGetter(TransmutingRecipe::cost),
        OUTPUT.fieldOf("output").forGetter(TransmutingRecipe::output)
    ).apply(instance, TransmutingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, TransmutingRecipe> STREAM_CODEC = StreamCodec.composite(
        Ingredient.CONTENTS_STREAM_CODEC, TransmutingRecipe::input,
        ByteBufCodecs.VAR_LONG, TransmutingRecipe::cost,
        ItemStackTemplate.STREAM_CODEC.apply(ByteBufCodecs.list(256)), TransmutingRecipe::output,
        TransmutingRecipe::new);

    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, HexicalMain.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, HexicalMain.MOD_ID);
    public static final DeferredHolder<RecipeType<?>, RecipeType<TransmutingRecipe>> TYPE = TYPES.register("transmuting",
        () -> RecipeType.simple(HexicalMain.id("transmuting")));
    private static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<TransmutingRecipe>> SERIALIZER = SERIALIZERS.register("transmuting",
        () -> new RecipeSerializer<>(CODEC, STREAM_CODEC));

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        SERIALIZERS.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
            (net.neoforged.neoforge.event.OnDatapackSyncEvent event) -> event.sendRecipes(TYPE.value()));
    }

    @Override public boolean matches(SingleRecipeInput input, Level level) { return this.input.test(input.item()); }
    @Override public ItemStack assemble(SingleRecipeInput input) { return output.getFirst().create(); }
    @Override public RecipeSerializer<TransmutingRecipe> getSerializer() { return SERIALIZER.value(); }
    @Override public RecipeType<TransmutingRecipe> getType() { return TYPE.value(); }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.CRAFTING_MISC; }
}
