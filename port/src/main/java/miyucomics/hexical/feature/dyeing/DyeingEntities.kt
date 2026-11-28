package miyucomics.hexical.feature.dyeing

import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.common.lib.HexItems
import miyucomics.hexical.feature.specklike.Figure
import miyucomics.hexical.mixin.ShulkerVariant
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.animal.feline.Cat
import net.minecraft.world.entity.animal.sheep.Sheep
import net.minecraft.world.entity.animal.wolf.Wolf
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.monster.Shulker
import net.minecraft.world.item.ItemStack
import java.util.Optional
import java.util.UUID

class DyeEntityHandler<T : Entity>(
    private val type: Class<T>,
    private val color: (T) -> DyeOption?,
    private val canDye: (T, DyeOption) -> Boolean,
    private val apply: (T, DyeOption) -> Unit
) {
    fun appliesTo(entity: Entity, dye: DyeOption) = type.isInstance(entity) && canDye(type.cast(entity), dye)
    fun colorOf(entity: Entity): DyeOption? = if (type.isInstance(entity)) color(type.cast(entity)) else null
    fun applyTo(entity: Entity, dye: DyeOption) {
        if (appliesTo(entity, dye)) apply(type.cast(entity), dye)
    }
}

inline fun <reified T : Entity> dyeHandler(
    noinline color: (T) -> DyeOption? = { null },
    noinline canDye: (T, DyeOption) -> Boolean = { _, _ -> true },
    noinline apply: (T, DyeOption) -> Unit
) = DyeEntityHandler(T::class.java, color, canDye, apply)

object DyeingEntityRegistry {
    private val handlers = mutableListOf(
        dyeHandler<ItemEntity>({ DyeFamilies.color(it.item.item) }, { entity, dye -> DyeFamilies.recolor(entity.item, dye) != null }) { entity, dye ->
            DyeFamilies.recolor(entity.item, dye)?.let(entity::setItem)
        },
        dyeHandler<Cat>({ DyeOption.fromDyeColor(it.collarColor) }, { _, dye -> dye.dye != null }) { entity, dye ->
            entity.setComponent(DataComponents.CAT_COLLAR, requireNotNull(dye.dye))
        },
        dyeHandler<Wolf>({ DyeOption.fromDyeColor(it.collarColor) }, { _, dye -> dye.dye != null }) { entity, dye ->
            entity.setComponent(DataComponents.WOLF_COLLAR, requireNotNull(dye.dye))
        },
        dyeHandler<Sheep>({ DyeOption.fromDyeColor(it.color) }, { _, dye -> dye.dye != null }) { entity, dye ->
            entity.color = requireNotNull(dye.dye)
        },
        dyeHandler<Shulker>({ DyeOption.fromDyeColor(it.color) }) { entity, dye ->
            (entity as ShulkerVariant).`hexical$setVariant`(Optional.ofNullable(dye.dye))
        },
        dyeHandler<Figure>(canDye = { _, dye -> dye.dye != null }) { entity, dye ->
            val pigment = HexItems.DYE_PIGMENTS.getValue(requireNotNull(dye.dye)).get()
            entity.pigment = FrozenPigment(ItemStack(pigment), UUID.randomUUID())
        }
    )

    fun register(handler: DyeEntityHandler<*>) {
        handlers.add(handler)
    }

    fun resolve(entity: Entity, dye: DyeOption) = handlers.firstOrNull { it.appliesTo(entity, dye) }
    fun getColor(entity: Entity): DyeOption? = handlers.firstNotNullOfOrNull { it.colorOf(entity) }
}
