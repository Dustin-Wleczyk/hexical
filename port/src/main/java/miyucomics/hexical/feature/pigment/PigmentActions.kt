package miyucomics.hexical.feature.pigment

import at.petrak.hexcasting.api.HexAPI
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getDouble
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.item.PigmentItem
import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.common.lib.HexItems
import miyucomics.hexical.feature.dyeing.DyeIota
import miyucomics.hexical.feature.dyeing.coloredDye
import miyucomics.hexpose.iotas.getItemType
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.DyeItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.phys.Vec3
import ram.talia.moreiotas.api.casting.iota.ItemStackIota
import ram.talia.moreiotas.api.casting.iota.ItemTypeIota

internal object PigmentActions {
    private fun dyeStack(dye: DyeColor) = ItemStack(HexItems.DYE_PIGMENTS.getValue(dye).get())

    private fun pigmentStack(stack: ItemStack) = when (stack.item) {
        is PigmentItem -> stack.copy()
        is DyeItem -> stack.get(DataComponents.DYE)?.let(::dyeStack)
        else -> null
    }

    fun convert(args: List<Iota>, env: CastingEnvironment): Iota {
        val caster = env.castingEntity ?: throw MishapBadCaster()
        val pigment = when (val value = args[0]) {
            is DyeIota -> FrozenPigment(dyeStack(value.coloredDye()), caster.uuid)
            is EntityIota -> when (val entity = args.getEntity(env.world, 0, 1)) {
                is Player -> HexAPI.instance().getPigment(entity)
                is ItemEntity -> {
                    env.assertEntityInRange(entity)
                    if (entity.item.item is PigmentItem) FrozenPigment(entity.item.copy(), caster.uuid) else null
                }
                else -> null
            }
            is ItemTypeIota -> pigmentStack(ItemStack(args.getItemType(0, 1)))?.let { FrozenPigment(it, caster.uuid) }
            is ItemStackIota -> pigmentStack(value.itemStack)?.let { FrozenPigment(it, caster.uuid) }
            else -> null
        } ?: throw MishapInvalidIota.of(args[0], 0, "to_pigment")
        return PigmentIota(pigment)
    }

    fun sample(args: List<Iota>): Iota {
        val color = args.pigment(3).colorProvider.getColor(args.getDouble(2, 3).toFloat(), args.getVec3(1, 3))
        return Vec3Iota(Vec3((color shr 16 and 255) / 255.0, (color shr 8 and 255) / 255.0, (color and 255) / 255.0))
    }

    fun takeOn(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        env.setPigment(args.pigment(1))
        return emptyList()
    }
}
