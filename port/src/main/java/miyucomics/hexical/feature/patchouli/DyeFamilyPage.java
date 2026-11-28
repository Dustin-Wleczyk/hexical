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

public final class DyeFamilyPage extends BookTextPage {
    public static final Identifier ID = HexicalMain.id("dye_family");
    private static BookPageType<DyeFamilyPage> type;
    private static final MapCodec<DyeFamilyPage> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.STRING.fieldOf("id").forGetter(DyeFamilyPage::getId),
        BookTextHolder.CODEC.fieldOf("text").forGetter(DyeFamilyPage::getText),
        Identifier.CODEC.fieldOf("family").forGetter(DyeFamilyPage::family),
        BookCondition.CODEC.optionalFieldOf("condition", new BookNoneCondition()).forGetter(DyeFamilyPage::getCondition)
    ).apply(instance, DyeFamilyPage::new));

    private final Identifier family;

    private DyeFamilyPage(String id, BookTextHolder text, Identifier family, BookCondition condition) {
        super(new BookTextHolder(""), text, false, false, id, condition);
        this.family = family;
    }

    public static void register() {
        type = BookPageTypeRegistry.register(ID, CODEC, ByteBufCodecs.fromCodecWithRegistries(CODEC.codec()));
    }

    public Identifier family() { return family; }
    @Override public BookPageType<DyeFamilyPage> type() { return type; }
}
