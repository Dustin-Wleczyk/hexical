package miyucomics.hexical.feature.jailbreak

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.casting.mishaps.MishapBadOffhandItem
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.utils.TreeList
import at.petrak.hexcasting.common.items.magic.ItemPackagedHex
import at.petrak.hexcasting.common.lib.HexDataComponents
import com.mojang.serialization.Codec
import miyucomics.hexical.HexicalMain
import miyucomics.hexical.feature.charming.Charm
import miyucomics.hexical.feature.curio.CurioItem
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.ItemStack
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent
import net.neoforged.neoforge.registries.DeferredRegister

object Jailbreak : SpellAction {
    override val argc = 0

    private val components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, HexicalMain.MOD_ID)
    private val cracked = components.register("cracked") { ->
        DataComponentType.builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build()
    }

    fun register(bus: IEventBus) {
        components.register(bus)
        NeoForge.EVENT_BUS.addListener(::tooltip)
    }

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val target = env.getHeldItemToOperateOn { it.item is ItemPackagedHex || it.item is CurioItem }?.stack()
            ?: throw MishapBadOffhandItem.of(null, "crackable_item")
        if (program(target) != null) throw ProgramAlreadyLoaded()
        return SpellAction.Result(Crack(target), MediaConstants.CRYSTAL_UNIT, emptyList())
    }

    private fun program(stack: ItemStack): List<Iota>? = when (stack.item) {
        is ItemPackagedHex -> stack.get(HexDataComponents.HEX_HOLDER_PATTERNS.get())
        is CurioItem -> Charm.program(stack)
        else -> null
    }

    private fun tooltip(event: ItemTooltipEvent) {
        val stack = event.itemStack
        if (stack.item !is ItemPackagedHex && stack.item !is CurioItem) return
        val marked = stack.get(cracked.get())
            ?: stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getBooleanOr("cracked", false)
        if (marked != true) return
        val instructions = program(stack)
        if (instructions == null) {
            event.toolTip.add(Component.translatable("hexical.cracked.cracked").withStyle(ChatFormatting.GOLD))
        } else {
            val shown = Component.empty()
            for (instruction in instructions) shown.append(instruction.display())
            event.toolTip.add(Component.translatable("hexical.cracked.hex", shown))
        }
    }

    private data class Crack(val target: ItemStack) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            target.set(cracked.get(), true)
        }
    }

    private class ProgramAlreadyLoaded : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(DyeColor.RED)
        override fun particleSpray(env: CastingEnvironment) = ParticleSpray.burst(env.mishapSprayPos(), 1.0)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context) = error("hexical:illegal_jailbreak")
        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>): TreeList<Iota> {
            env.mishapEnvironment.blind(300)
            return stack
        }
    }
}
