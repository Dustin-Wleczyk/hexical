package miyucomics.hexical.feature.patchouli;

import com.klikli_dev.modonomicon.book.BookTextHolder;
import com.klikli_dev.modonomicon.book.conditions.BookCondition;
import com.klikli_dev.modonomicon.book.conditions.BookNoneCondition;
import com.klikli_dev.modonomicon.book.page.BookTextPage;
import com.klikli_dev.modonomicon.data.BookPageType;
import com.klikli_dev.modonomicon.registry.BookPageTypeRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import miyucomics.hexical.HexicalMain;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;

public final class FloraPage extends BookTextPage {
    public static final Identifier ID = HexicalMain.id("flora");
    private static BookPageType<FloraPage> type;
    private static final MapCodec<FloraPage> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.STRING.fieldOf("id").forGetter(FloraPage::getId),
        BookTextHolder.CODEC.fieldOf("title").forGetter(FloraPage::getTitle),
        BookTextHolder.CODEC.fieldOf("text").forGetter(FloraPage::getText),
        Identifier.CODEC.fieldOf("recipe").forGetter(FloraPage::recipe),
        BookCondition.CODEC.optionalFieldOf("condition", new BookNoneCondition()).forGetter(FloraPage::getCondition)
    ).apply(instance, FloraPage::new));

    private final Identifier recipe;

    private FloraPage(String id, BookTextHolder title, BookTextHolder text, Identifier recipe, BookCondition condition) {
        super(title, text, false, false, id, condition);
        this.recipe = recipe;
    }

    public static void register() {
        type = BookPageTypeRegistry.register(ID, CODEC, ByteBufCodecs.fromCodecWithRegistries(CODEC.codec()));
    }

    public Identifier recipe() { return recipe; }
    @Override public BookPageType<FloraPage> type() { return type; }
}
