package miyucomics.hexical.feature.babelbug

import at.petrak.hexcasting.api.HexAPI
import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.eval.env.PlayerBasedCastEnv
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM
import at.petrak.hexcasting.api.casting.eval.vm.LegacyContinuationNbt
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.item.IotaHolderItem
import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.api.utils.TreeList
import at.petrak.hexcasting.common.lib.HexDataComponents
import com.mojang.serialization.Codec
import miyucomics.hexical.HexicalMain
import miyucomics.hexical.misc.carriedItems
import miyucomics.hexpose.iotas.DisplayIota
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.NbtOps
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.resources.RegistryOps
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Rarity
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.level.Level
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.ServerChatEvent
import net.neoforged.neoforge.registries.DeferredRegister

object Babelbug {
    private val items = DeferredRegister.createItems(HexicalMain.MOD_ID)
    private val sounds = DeferredRegister.create(Registries.SOUND_EVENT, HexicalMain.MOD_ID)
    private val components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, HexicalMain.MOD_ID)
    private val item = items.registerItem("babelbug") { Bug(it.stacksTo(1).rarity(Rarity.UNCOMMON)) }
    private val chirp = sounds.register("babelbug_chirps", SoundEvent::createVariableRangeEvent)
    private val active = components.register("babelbug_active") { ->
        DataComponentType.builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build()
    }

    fun register(bus: IEventBus) {
        items.register(bus)
        sounds.register(bus)
        components.register(bus)
        NeoForge.EVENT_BUS.addListener(::decorate)
    }

    private fun decorate(event: ServerChatEvent) {
        val sender = event.player
        if (sender.isSpectator || !sender.isAlive) return
        val level = sender.level()
        val instructions = carriedItems(sender).firstNotNullOfOrNull { stack ->
            if (stack.item !== item.get() || !enabled(stack)) return@firstNotNullOfOrNull null
            stack.get(HexDataComponents.HEX_HOLDER_PATTERNS.get()) ?: legacyProgram(stack, sender)
        } ?: return
        val message = DisplayIota.createSanitized(Component.literal(event.message.string))
        val vm = CastingVM(CastingImage().copy(stack = TreeList.from(listOf(message))), BugEnvironment(sender))
        vm.queueExecuteAndWrapIotas(instructions, level)
        val output = vm.image.stack.lastOrNull()
        if (output == null) event.isCanceled = true
        else event.message = output.display()
    }

    private fun enabled(stack: ItemStack) = stack.get(active.get())
        ?: stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getBooleanOr("active", false) ?: false

    private fun legacyProgram(stack: ItemStack, sender: ServerPlayer): List<Iota>? {
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getList("program")?.orElse(null) ?: return null
        return try {
            val ops = RegistryOps.create(NbtOps.INSTANCE, sender.level().registryAccess())
            IotaType.TYPED_CODEC.listOf().parse(ops, LegacyContinuationNbt.iotas(tag)).result().orElse(null)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun removeLegacy(stack: ItemStack, key: String) {
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return
        if (!tag.contains(key)) return
        tag.remove(key)
        if (tag.isEmpty) stack.remove(DataComponents.CUSTOM_DATA)
        else CustomData.set(DataComponents.CUSTOM_DATA, stack, tag)
    }

    private class Bug(properties: Properties) : Item(properties), IotaHolderItem {
        override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
            if (player is ServerPlayer) {
                val stack = player.getItemInHand(hand)
                val wasOn = enabled(stack)
                removeLegacy(stack, "active")
                if (wasOn) stack.remove(active.get()) else stack.set(active.get(), true)
                level.playSound(null, player, chirp.get(), SoundSource.MASTER, 1f, 1f)
            }
            return InteractionResult.SUCCESS
        }

        override fun writeable(stack: ItemStack) = true
        override fun readIota(stack: ItemStack): Iota? = null
        override fun canWrite(stack: ItemStack, iota: Iota?) =
            iota == null || (iota is ListIota && !IotaType.isTooLargeToSerialize(iota.list))

        override fun writeDatum(stack: ItemStack, iota: Iota?) {
            when (iota) {
                is ListIota -> stack.set(HexDataComponents.HEX_HOLDER_PATTERNS.get(), iota.list.toList())
                null -> stack.remove(HexDataComponents.HEX_HOLDER_PATTERNS.get())
                else -> return
            }
            removeLegacy(stack, "program")
        }
    }

    private class BugEnvironment(caster: ServerPlayer) : PlayerBasedCastEnv(caster, InteractionHand.MAIN_HAND) {
        override fun getCastingHand() = castingHand
        override fun getPigment() = HexAPI.instance().getPigment(caster)
        override fun produceParticles(particles: ParticleSpray, pigment: FrozenPigment) = Unit
        override fun extractMediaEnvironment(cost: Long, simulate: Boolean) =
            if (caster.isCreative) 0 else extractMediaFromInventory(cost, true, simulate)
    }
}
