package miyucomics.hexical.feature.driver_dot

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastResult
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.ResolvedPatternType
import at.petrak.hexcasting.api.casting.eval.env.PlayerBasedCastEnv
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM
import at.petrak.hexcasting.api.casting.eval.vm.FrameEvaluate
import at.petrak.hexcasting.api.casting.eval.vm.LegacyContinuationNbt
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.getPattern
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.PatternIota
import at.petrak.hexcasting.api.casting.math.HexAngle
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.api.casting.math.HexPattern
import at.petrak.hexcasting.api.casting.mishaps.MishapBadOffhandItem
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.mishaps.MishapOthersName
import at.petrak.hexcasting.api.utils.TreeList
import at.petrak.hexcasting.common.lib.hex.HexEvalSounds
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import java.util.Optional
import java.util.function.Consumer
import miyucomics.hexical.HexicalMain
import miyucomics.hexical.misc.carriedItems
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.NbtOps
import net.minecraft.network.chat.Component
import net.minecraft.resources.RegistryOps
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Rarity
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister

object DriverDots : SpellAction {
    override val argc = 2

    private val items = DeferredRegister.createItems(HexicalMain.MOD_ID)
    private val components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, HexicalMain.MOD_ID)
    private val configured = components.register("driver_dot") { ->
        DataComponentType.builder<Program>().persistent(Program.CODEC).build()
    }

    fun register(bus: IEventBus) {
        for (tier in Tier.entries) items.registerItem(tier.id + "_driver_dot") { Dot(it, tier) }
        items.register(bus)
        components.register(bus)
    }

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val stack = env.getHeldItemToOperateOn { it.item is Dot }?.stack()
            ?: throw MishapBadOffhandItem.of(null, "driver_dot")
        val key = args.getPattern(0, argc)
        val program = args.getList(1, argc).toList()
        val mishap = MishapOthersName.getTrueNameMishapFromDatum(env.world, args[1], env.castingEntity as? ServerPlayer)
        if (mishap != null) throw mishap
        if (IotaType.isTooLargeToSerialize(program)) throw MishapInvalidIota.ofType(args[1], 0, "list")
        val tier = (stack.item as Dot).tier
        return SpellAction.Result(Configure(stack, Program(key.takeUnless { tier == Tier.NETHERITE }, program)), 0, emptyList())
    }

    @JvmStatic
    fun unrecognizedPattern(vm: CastingVM, original: PatternIota, continuation: SpellContinuation): CastResult? {
        val dots = programs(vm)
        val signature = original.pattern.signature
        val key = signature.toAnglesString()
        val copper = dots.firstOrNull { it.tier == Tier.COPPER && it.program.key?.signature == signature }
        if (copper != null) {
            val stack = vm.image.stack.appendedAll(copper.program.instructions)
            return resolution(vm, original, continuation, stack)
        }
        val iron = dots.firstOrNull { it.tier == Tier.IRON && it.program.key?.signature == signature }
        if (iron != null) return run(vm, original, continuation, iron.program, false)

        val gold = dots.firstOrNull {
            val prefix = it.program.key?.signature?.toAnglesString()
            it.tier == Tier.GOLD && prefix != null && key.startsWith(prefix)
        }
        if (gold != null) return run(vm, original, continuation, gold.program, true)
        return netherite(vm, original, continuation, dots)
    }

    @JvmStatic
    fun unrecognizedValue(vm: CastingVM, original: Iota, continuation: SpellContinuation): CastResult? =
        if (original.executable()) null else netherite(vm, original, continuation, programs(vm))

    private fun netherite(vm: CastingVM, original: Iota, continuation: SpellContinuation,
                          dots: List<Installed>): CastResult? =
        dots.firstOrNull { it.tier == Tier.NETHERITE }?.let { run(vm, original, continuation, it.program, true) }

    private fun programs(vm: CastingVM): List<Installed> {
        val env = vm.env as? PlayerBasedCastEnv ?: return emptyList()
        val player = env.castingEntity as? ServerPlayer ?: return emptyList()
        return carriedItems(player).mapNotNull { stack ->
            val dot = stack.item as? Dot ?: return@mapNotNull null
            val program = stack.get(configured.get()) ?: legacy(stack, dot.tier, env.world) ?: return@mapNotNull null
            Installed(dot.tier, program)
        }.toList()
    }

    private fun legacy(stack: ItemStack, tier: Tier, level: ServerLevel): Program? {
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return null
        val old = tag.getList("program").orElse(null) ?: return null
        val key = if (tier == Tier.NETHERITE) null else {
            val signature = tag.getString("pattern").orElse(null) ?: return null
            if (!signature.all { HexAngle.fromChar(it) != null }) return null
            HexPattern.fromAngleString(signature, HexDir.EAST, false)
        }
        return try {
            val data = RegistryOps.create(NbtOps.INSTANCE, level.registryAccess())
            IotaType.TYPED_CODEC.listOf().parse(data, LegacyContinuationNbt.iotas(old))
                .result().orElse(null)?.let { Program(key, it) }
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun run(vm: CastingVM, iota: Iota, next: SpellContinuation, program: Program, supplyInput: Boolean): CastResult {
        val continuation = next.pushFrame(FrameEvaluate(TreeList.from(program.instructions), false))
        val stack = if (supplyInput) vm.image.stack.appended(iota) else vm.image.stack
        return resolution(vm, iota, continuation, stack)
    }

    private fun resolution(vm: CastingVM, iota: Iota, continuation: SpellContinuation, stack: TreeList<Iota>) =
        CastResult(iota, continuation, vm.image.copy(stack = stack, opsConsumed = vm.image.opsConsumed + 1),
            emptyList(), ResolvedPatternType.EVALUATED, HexEvalSounds.NOTHING.get())

    private data class Installed(val tier: Tier, val program: Program)

    private enum class Tier(val id: String) {
        COPPER("copper"), IRON("iron"), GOLD("gold"), NETHERITE("netherite")
    }

    private data class Program(val key: HexPattern?, val instructions: List<Iota>) {
        companion object {
            val CODEC: Codec<Program> = RecordCodecBuilder.create { builder ->
                builder.group(
                    HexPattern.CODEC.optionalFieldOf("key").forGetter { Optional.ofNullable(it.key) },
                    IotaType.TYPED_CODEC.listOf().fieldOf("instructions").forGetter(Program::instructions)
                ).apply(builder) { path, instructions -> Program(path.orElse(null), instructions) }
            }
        }
    }

    private data class Configure(val stack: ItemStack, val program: Program) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            stack.set(configured.get(), program)
        }
    }

    private class Dot(properties: Properties, val tier: Tier) : Item(properties.stacksTo(1).rarity(Rarity.UNCOMMON)) {
        override fun appendHoverText(stack: ItemStack, context: TooltipContext, display: TooltipDisplay,
                                     lines: Consumer<Component>, flag: TooltipFlag) {
            val program = stack.get(configured.get()) ?: return
            program.key?.let {
                lines.accept(Component.translatable("hexical.driver_dot.pattern", PatternIota(it).display()).withStyle(ChatFormatting.GRAY))
            }
            val shown = Component.empty()
            for (iota in program.instructions) shown.append(iota.display())
            lines.accept(Component.translatable("hexical.driver_dot.program", shown).withStyle(ChatFormatting.GRAY))
        }
    }
}
