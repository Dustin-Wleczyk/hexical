package miyucomics.hexical.feature.grimoire

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.getPattern
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.PatternIota
import at.petrak.hexcasting.api.casting.math.HexAngle
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.api.casting.math.HexPattern
import at.petrak.hexcasting.api.casting.math.HexSignature
import at.petrak.hexcasting.api.casting.mishaps.MishapBadOffhandItem
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.mishaps.MishapOthersName
import com.mojang.serialization.Codec
import com.mojang.serialization.DataResult
import com.mojang.serialization.codecs.RecordCodecBuilder
import miyucomics.hexical.HexicalMain
import miyucomics.hexical.misc.carriedItems
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import java.util.function.Consumer

object Grimoire {
    private const val MAX_PAGES = 512
    private val components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, HexicalMain.MOD_ID)
    private val items = DeferredRegister.createItems(HexicalMain.MOD_ID)
    private val signatureKey = Codec.STRING.validate { text ->
        if (text.all { HexAngle.fromChar(it) != null }) DataResult.success(text)
        else DataResult.error { "Invalid grimoire angle signature" }
    }.xmap({ HexPattern.fromAngleString(it, HexDir.EAST, false).signature }, HexSignature::toAnglesString)
    private val pagesCodec = Codec.unboundedMap(signatureKey, Page.CODEC).validate { book ->
        if (book.size <= MAX_PAGES) DataResult.success(book) else DataResult.error { "Too many grimoire pages" }
    }
    private val pages = components.register("grimoire_pages") { ->
        DataComponentType.builder<Map<HexSignature, Page>>()
            .persistent(pagesCodec)
            .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(pagesCodec))
            .build()
    }
    private val item = items.registerItem("grimoire") { GrimoireItem(it.stacksTo(1)) }

    internal fun register(bus: IEventBus) {
        components.register(bus)
        items.register(bus)
    }

    private fun pages(stack: ItemStack): Map<HexSignature, Page> = stack.getOrDefault(pages.get(), emptyMap())

    private fun held(env: CastingEnvironment): ItemStack =
        env.getHeldItemToOperateOn { it.`is`(item.get()) }?.stack() ?: throw MishapBadOffhandItem.of(null, "grimoire")

    internal fun index(env: CastingEnvironment): List<Iota> =
        listOf(ListIota(pages(held(env)).map { (signature, page) -> PatternIota(HexPattern(page.direction, signature)) }))

    internal val write: SpellAction = object : SpellAction {
        override val argc = 2

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val stack = held(env)
            val pattern = args.getPattern(0, argc)
            val contents = args.getList(1, argc).toList()
            val stored = pages(stack)
            if (stored.size >= MAX_PAGES && pattern.signature !in stored) {
                throw MishapBadOffhandItem.of(null, "nonfull_grimoire")
            }
            val nameMishap = MishapOthersName.getTrueNameMishapFromDatum(env.world, args[1], env.castingEntity as? ServerPlayer)
            if (nameMishap != null) throw nameMishap
            if (IotaType.isTooLargeToSerialize(contents)) throw MishapInvalidIota.ofType(args[1], 0, "list")
            return SpellAction.Result(Change(stack, pattern.signature, Page(pattern.orientation, contents)), 0, emptyList())
        }
    }

    internal val erase: SpellAction = object : SpellAction {
        override val argc = 1

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result =
            SpellAction.Result(Change(held(env), args.getPattern(0, argc).signature, null), 0, emptyList())
    }

    @JvmStatic
    fun expand(vm: CastingVM, input: List<Iota>): List<Iota> {
        val pattern = input.singleOrNull() as? PatternIota ?: return input
        val staff = vm.env as? StaffCastEnv ?: return input
        if (vm.image.escapeNext) return input
        val player = staff.castingEntity as? ServerPlayer ?: return input
        return carriedItems(player).firstNotNullOfOrNull { stack -> pages(stack)[pattern.pattern.signature]?.contents } ?: input
    }

    private data class Page(val direction: HexDir, val contents: List<Iota>) {
        companion object {
            val CODEC: Codec<Page> = RecordCodecBuilder.create { builder ->
                builder.group(
                    HexDir.CODEC.fieldOf("direction").forGetter(Page::direction),
                    IotaType.TYPED_CODEC.listOf().fieldOf("contents").forGetter(Page::contents)
                ).apply(builder, ::Page)
            }
        }
    }

    private data class Change(val stack: ItemStack, val signature: HexSignature, val entry: Page?) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val updated = pages(stack).toMutableMap()
            if (entry == null) updated.remove(signature) else updated[signature] = entry
            if (updated.isEmpty()) stack.remove(pages.get()) else stack.set(pages.get(), updated.toMap())
        }
    }

    private class GrimoireItem(properties: Properties) : Item(properties) {
        override fun appendHoverText(stack: ItemStack, context: TooltipContext, display: TooltipDisplay,
                                     tooltip: Consumer<Component>, flag: TooltipFlag) {
            val entries = pages(stack)
            if (entries.isNotEmpty()) {
                val text = Component.translatable("hexical.grimoire.contains")
                entries.entries.forEachIndexed { index, (signature, page) ->
                    if (index > 0) text.append(", ")
                    text.append(PatternIota(HexPattern(page.direction, signature)).display())
                }
                tooltip.accept(text.withStyle(ChatFormatting.GRAY))
            }
            super.appendHoverText(stack, context, display, tooltip, flag)
        }
    }
}
