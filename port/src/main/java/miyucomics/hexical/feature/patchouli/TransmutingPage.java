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

public final class TransmutingPage extends BookTextPage {
    public static final Identifier ID = HexicalMain.id("transmuting");
    private static BookPageType<TransmutingPage> type;
    private static final MapCodec<TransmutingPage> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.STRING.fieldOf("id").forGetter(TransmutingPage::getId),
        BookTextHolder.CODEC.fieldOf("title").forGetter(TransmutingPage::getTitle),
        BookTextHolder.CODEC.fieldOf("text").forGetter(TransmutingPage::getText),
        Identifier.CODEC.fieldOf("recipe").forGetter(TransmutingPage::recipe),
        BookCondition.CODEC.optionalFieldOf("condition", new BookNoneCondition()).forGetter(TransmutingPage::getCondition)
    ).apply(instance, TransmutingPage::new));

    private final Identifier recipe;

    private TransmutingPage(String id, BookTextHolder title, BookTextHolder text, Identifier recipe, BookCondition condition) {
        super(title, text, false, false, id, condition);
        this.recipe = recipe;
    }

    public static void register() {
        type = BookPageTypeRegistry.register(ID, CODEC, ByteBufCodecs.fromCodecWithRegistries(CODEC.codec()));
    }

    public Identifier recipe() { return recipe; }
    @Override public BookPageType<TransmutingPage> type() { return type; }
}
