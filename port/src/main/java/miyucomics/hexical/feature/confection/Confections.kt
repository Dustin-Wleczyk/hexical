package miyucomics.hexical.feature.confection

import at.petrak.hexcasting.api.HexAPI
import at.petrak.hexcasting.api.addldata.ADMediaHolder
import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.PlayerBasedCastEnv
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.GarbageIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.mishaps.MishapOthersName
import at.petrak.hexcasting.api.casting.mishaps.MishapStackSize
import at.petrak.hexcasting.api.item.IotaHolderItem
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.api.utils.TreeList
import at.petrak.hexcasting.common.lib.HexDataComponents
import at.petrak.hexcasting.forge.cap.HexCapabilities
import at.petrak.hexcasting.forge.cap.adimpl.CapStaticMediaHolder
import miyucomics.hexical.HexicalMain
import net.minecraft.ChatFormatting
import net.minecraft.advancements.triggers.PlayerTrigger
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.food.FoodProperties
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.Consumables
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent
import net.neoforged.neoforge.registries.DeferredRegister
import java.util.function.Consumer
import java.util.function.Supplier

internal object Confections {
    private val items = DeferredRegister.createItems(HexicalMain.MOD_ID)
    private val triggers = DeferredRegister.create(Registries.TRIGGER_TYPE, HexicalMain.MOD_ID)
    private val quine = triggers.register("hextito_quine", Supplier(::PlayerTrigger))
    private val gummy = items.registerSimpleItem("hex_gummy") { properties ->
        properties.food(FoodProperties.Builder().nutrition(2).saturationModifier(0.5f).alwaysEdible().build(),
            Consumables.defaultFood().consumeSeconds(0.8f).build())
    }
    private val hexburst = items.registerItem("hexburst", ::HexburstItem) { properties -> candyProperties(properties) }
    private val hextito = items.registerItem("hextito", ::HextitoItem) { properties -> candyProperties(properties) }

    fun register(bus: IEventBus) {
        items.register(bus)
        triggers.register(bus)
        bus.addListener { event: RegisterCapabilitiesEvent ->
            event.registerItem(HexCapabilities.Item.MEDIA, { stack, _ ->
                CapStaticMediaHolder({ MediaConstants.DUST_UNIT / 10 }, ADMediaHolder.AMETHYST_DUST_PRIORITY, stack)
            }, gummy.get())
        }
    }

    val conjureGummy = object : SpellAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val pos = args.getVec3(0, argc)
            env.assertVecInRange(pos)
            return SpellAction.Result(DropCandy(pos, ItemStack(gummy.get())), MediaConstants.DUST_UNIT, emptyList())
        }
    }

    val conjureHexburst = object : SpellAction {
        override val argc = 2
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val pos = args.getVec3(0, argc)
            env.assertVecInRange(pos)
            val datum = args[1]
            validate(datum, env)
            val result = ItemStack(hexburst.get())
            result.set(HexDataComponents.IOTA_HOLDER_IOTA.get(), datum)
            return SpellAction.Result(DropCandy(pos, result), MediaConstants.DUST_UNIT / 2,
                listOf(ParticleSpray.burst(pos, 1.0)))
        }
    }

    val conjureHextito = object : SpellAction {
        override val argc = 2
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val pos = args.getVec3(0, argc)
            env.assertVecInRange(pos)
            val program = args.getList(1, argc).toList()
            validate(args[1], env)
            val result = ItemStack(hextito.get())
            result.set(HexDataComponents.HEX_HOLDER_PATTERNS.get(), program)
            return SpellAction.Result(DropCandy(pos, result, true), MediaConstants.DUST_UNIT / 2,
                listOf(ParticleSpray.burst(pos, 1.0)))
        }
    }

    private fun validate(datum: Iota, env: CastingEnvironment) {
        MishapOthersName.getTrueNameMishapFromDatum(env.world, datum, env.castingEntity as? ServerPlayer)?.let { throw it }
        if (IotaType.isTooLargeToSerialize(listOf(datum))) throw MishapStackSize()
    }

    private class DropCandy(val position: Vec3, val stack: ItemStack, val pizza: Boolean = false) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val item = ItemEntity(env.world, position.x, position.y, position.z, stack)
            if (pizza) item.setPickUpDelay(1)
            if (env.world.addFreshEntity(item) && pizza && env is HextitoEnvironment) {
                (env.castingEntity as? ServerPlayer)?.let { quine.get().trigger(it) }
            }
        }
    }

    private fun candyProperties(properties: Item.Properties) = properties.stacksTo(16)
        .food(FoodProperties.Builder().alwaysEdible().build(), Consumables.defaultFood().consumeSeconds(0.5f).build())
}

internal class HexburstItem(properties: Properties) : Item(properties), IotaHolderItem {
    override fun writeable(stack: ItemStack) = false
    override fun canWrite(stack: ItemStack, iota: Iota?) = false
    override fun writeDatum(stack: ItemStack, iota: Iota?) = Unit

    override fun finishUsingItem(stack: ItemStack, world: Level, user: LivingEntity): ItemStack {
        if (!stack.isEmpty && user is ServerPlayer) {
            val api = HexAPI.instance()
            val image = api.getStaffcastVM(user, InteractionHand.MAIN_HAND).image
            val datum = readIota(stack) ?: GarbageIota()
            val updated = if (image.parenCount == 0) image.copy(stack = image.stack.appended(datum))
                          else image.withNewParenthesized(datum, false)
            api.setStaffcastImage(user, updated)
        }
        return super.finishUsingItem(stack, world, user)
    }

    override fun appendHoverText(stack: ItemStack, context: TooltipContext, display: TooltipDisplay,
                                 tooltip: Consumer<Component>, flag: TooltipFlag) {
        readIota(stack)?.let {
            tooltip.accept(Component.translatable("hexical.hexburst.iota", it.display()).withStyle(ChatFormatting.GRAY))
        }
    }
}

private class HextitoItem(properties: Properties) : Item(properties) {
    override fun finishUsingItem(stack: ItemStack, world: Level, user: LivingEntity): ItemStack {
        if (!stack.isEmpty && user is ServerPlayer) {
            val api = HexAPI.instance()
            val image = api.getStaffcastVM(user, user.usedItemHand).image
            val program = stack.get(HexDataComponents.HEX_HOLDER_PATTERNS.get())
            if (image.parenCount == 0 && program != null) {
                val vm = CastingVM(image.withOverriddenUsedOps(0), HextitoEnvironment(user))
                vm.queueExecuteAndWrapIotas(TreeList.from(program), user.level())
                api.setStaffcastImage(user, vm.image.withOverriddenUsedOps(0))
            }
        }
        return super.finishUsingItem(stack, world, user)
    }

    override fun appendHoverText(stack: ItemStack, context: TooltipContext, display: TooltipDisplay,
                                 tooltip: Consumer<Component>, flag: TooltipFlag) {
        val program = stack.get(HexDataComponents.HEX_HOLDER_PATTERNS.get()) ?: return
        val text = Component.empty()
        for (operation in program) text.append(operation.display())
        tooltip.accept(Component.translatable("hexical.hextito.hex", text).withStyle(ChatFormatting.GRAY))
    }
}

private class HextitoEnvironment(player: ServerPlayer) : PlayerBasedCastEnv(player, InteractionHand.MAIN_HAND) {
    override fun getCastingHand() = InteractionHand.MAIN_HAND
    override fun getPigment(): FrozenPigment = HexAPI.instance().getPigment(caster)
    override fun produceParticles(particles: ParticleSpray, pigment: FrozenPigment) = Unit
    override fun extractMediaEnvironment(costLeft: Long, simulate: Boolean): Long =
        if (caster.isCreative) 0 else extractMediaFromInventory(costLeft, canOvercast(), simulate)
}
