package miyucomics.hexical.feature.prestidigitation

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import miyucomics.hexical.mixin.prestidigitation.CreeperAccess
import miyucomics.hexical.mixin.prestidigitation.FoxAccess
import miyucomics.hexical.mixin.prestidigitation.LlamaAccess
import miyucomics.hexical.mixin.prestidigitation.PufferfishAccess
import miyucomics.hexical.mixin.prestidigitation.SquidAccess
import miyucomics.hexical.mixin.prestidigitation.WolfAccess
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.animal.equine.Llama
import net.minecraft.world.entity.animal.feline.Cat
import net.minecraft.world.entity.animal.fish.Pufferfish
import net.minecraft.world.entity.animal.fox.Fox
import net.minecraft.world.entity.animal.panda.Panda
import net.minecraft.world.entity.animal.squid.Squid
import net.minecraft.world.entity.animal.wolf.Wolf
import net.minecraft.world.entity.decoration.ArmorStand
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity
import net.minecraft.world.entity.item.PrimedTnt
import net.minecraft.world.entity.monster.Creeper
import net.minecraft.world.entity.monster.Enderman
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Blocks
import net.neoforged.neoforge.common.IShearable

internal object PrestidigitationEntities {
    fun resolve(env: CastingEnvironment, entity: Entity): (() -> Unit)? = when (entity) {
        is ArmorStand -> ({
            entity.setShowArms(!entity.showArms())
            entity.playSound(SoundEvents.ARMOR_STAND_PLACE, 1f, 1f)
        })
        is PrimedTnt -> ({
            val world = env.world
            val pos = entity.blockPosition()
            if (world.getBlockState(pos).canBeReplaced()) world.setBlockAndUpdate(pos, Blocks.TNT.defaultBlockState())
            entity.discard()
        })
        is Creeper -> ({
            if (entity.isIgnited) {
                entity.entityData.set(CreeperAccess.hexicalIgnited(), false)
                entity.setSwellDir(-1)
            } else entity.ignite()
        })
        is Pufferfish -> ({
            if (entity.puffState != 2) {
                entity.playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 1f, 1f)
                val access = entity as PufferfishAccess
                access.hexicalSetInflate(0)
                access.hexicalSetDeflate(0)
                entity.puffState = 2
            }
        })
        is Panda -> ({ entity.sneeze(true) })
        is Wolf -> ({ (entity as WolfAccess).hexicalSetWet(true) })
        is Cat -> ({ entity.hiss() })
        is Squid -> ({ (entity as SquidAccess).hexicalSpawnInk() })
        is Enderman -> ({ entity.target = env.castingEntity })
        is Fox -> ({
            (entity as FoxAccess).hexicalSpit(entity.getItemBySlot(EquipmentSlot.MAINHAND))
            entity.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY)
        })
        is Llama -> ({ env.castingEntity?.let { (entity as LlamaAccess).hexicalSpit(it) } })
        is LeashFenceKnotEntity -> ({
            entity.dropItem(env.world, env.castingEntity)
            entity.kill(env.world, env.castingEntity)
        })
        is IShearable -> shear(env, entity, entity)
        else -> null
    }

    private fun shear(env: CastingEnvironment, entity: Entity, shearable: IShearable): (() -> Unit)? {
        val player = env.castingEntity as? Player
        val world = env.world
        if (!shearable.isShearable(player, ItemStack.EMPTY, world, entity.blockPosition())) return null
        return {
            val pos = entity.blockPosition()
            if (shearable.isShearable(player, ItemStack.EMPTY, world, pos)) {
                for (drop in shearable.onSheared(player, ItemStack.EMPTY, world, pos)) shearable.spawnShearedDrop(world, pos, drop)
            }
        }
    }
}
