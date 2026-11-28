package miyucomics.hexical.feature.flora;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import miyucomics.hexical.HexicalMain;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public record ConjureFloraRecipe(BlockState block, long cost) implements Recipe<RecipeInput> {
    private static final MapCodec<ConjureFloraRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        BlockState.CODEC.fieldOf("block").forGetter(ConjureFloraRecipe::block),
        Codec.LONG.validate(cost -> cost >= 0 ? DataResult.success(cost)
            : DataResult.error(() -> "Flora cost must be nonnegative")).fieldOf("cost").forGetter(ConjureFloraRecipe::cost)
    ).apply(instance, ConjureFloraRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, ConjureFloraRecipe> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT.map(Block::stateById, Block::getId), ConjureFloraRecipe::block,
        ByteBufCodecs.VAR_LONG, ConjureFloraRecipe::cost,
        ConjureFloraRecipe::new
    );

    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, HexicalMain.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, HexicalMain.MOD_ID);
    public static final Supplier<RecipeType<ConjureFloraRecipe>> TYPE = TYPES.register("conjure_flora",
        () -> RecipeType.simple(HexicalMain.id("conjure_flora")));
    private static final Supplier<RecipeSerializer<ConjureFloraRecipe>> SERIALIZER = SERIALIZERS.register("conjure_flora",
        () -> new RecipeSerializer<>(CODEC, STREAM_CODEC));

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        SERIALIZERS.register(bus);
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.sendRecipes(TYPE.get()));
    }

    @Override public boolean matches(RecipeInput input, Level world) { return false; }
    @Override public ItemStack assemble(RecipeInput input) { return ItemStack.EMPTY; }
    @Override public RecipeSerializer<ConjureFloraRecipe> getSerializer() { return SERIALIZER.get(); }
    @Override public RecipeType<ConjureFloraRecipe> getType() { return TYPE.get(); }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.CRAFTING_MISC; }
}
