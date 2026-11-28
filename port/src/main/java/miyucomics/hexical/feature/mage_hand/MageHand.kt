package miyucomics.hexical.feature.mage_hand

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBool
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import com.mojang.authlib.GameProfile
import net.minecraft.server.level.ServerPlayer
import net.minecraft.util.Util
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.Pose
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.projectile.ProjectileUtil
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.ClipContext
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import net.neoforged.neoforge.common.util.FakePlayer
import kotlin.math.atan2
import kotlin.math.hypot

internal object MageHand : SpellAction {
    override val argc = 4
    private const val REACH = 4.5
    private const val PROFILE_NAME = "[Hexical Mage Hand]"

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val source = when (val first = args[0]) {
            is NullIota -> null
            is EntityIota -> (first.getEntity(env.world) as? ItemEntity)
                ?.also(env::assertEntityInRange) ?: throw MishapInvalidIota.of(first, 3, "item_entity_or_null")
            else -> throw MishapInvalidIota.of(first, 3, "item_entity_or_null")
        }
        val position = args.getVec3(1, argc)
        env.assertVecInRange(position)
        val direction = args.getVec3(2, argc).normalize()
        if (direction == Vec3.ZERO || !direction.lengthSqr().isFinite()) {
            throw MishapInvalidIota.of(args[2], 1, "vector")
        }
        return SpellAction.Result(Use(source, position, direction, args.getBool(3, argc)), MediaConstants.DUST_UNIT, listOf())
    }

    private data class Use(val source: ItemEntity?, val position: Vec3, val direction: Vec3, val sneaking: Boolean) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val level = env.world
            if (source != null && (source.isRemoved || source.level() !== level || source.item.isEmpty)) return
            val owner = env.castingEntity as? ServerPlayer
            val item = source?.item?.copy() ?: ItemStack.EMPTY
            val origin = source?.position() ?: position
            val hand = InteractionHand.MAIN_HAND
            val user = FakePlayer(level, GameProfile(owner?.uuid ?: Util.NIL_UUID, PROFILE_NAME))
            val pose = if (sneaking) Pose.CROUCHING else Pose.STANDING
            user.setPose(pose)
            user.setShiftKeyDown(sneaking)
            user.setPos(position.subtract(0.0, user.getEyeHeight(pose).toDouble(), 0.0))
            user.yRot = Math.toDegrees(atan2(-direction.x, direction.z)).toFloat()
            user.yHeadRot = user.yRot
            user.xRot = Math.toDegrees(atan2(-direction.y, hypot(direction.x, direction.z))).toFloat()
            user.setItemInHand(hand, item)
            if (source != null) source.item = ItemStack.EMPTY

            try {
                interact(env, user)
            } finally {
                user.stopUsingItem()
                val remaining = user.getItemInHand(hand)
                user.setItemInHand(hand, ItemStack.EMPTY)
                if (source != null && !source.isRemoved && source.item.isEmpty) {
                    if (remaining.isEmpty) source.discard() else source.item = remaining
                } else if (!remaining.isEmpty) {
                    returnStack(env, origin, remaining)
                }
                val inventory = user.inventory
                for (slot in 0 until inventory.containerSize) {
                    val extra = inventory.removeItemNoUpdate(slot)
                    if (!extra.isEmpty) returnStack(env, origin, extra)
                }
            }
        }

        private fun interact(env: CastingEnvironment, user: FakePlayer) {
            val level = env.world
            val hand = InteractionHand.MAIN_HAND
            val end = position.add(direction.scale(REACH))
            val block = level.clip(ClipContext(position, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, user))
            val entity = ProjectileUtil.getEntityHitResult(user, position, end, AABB(position, end).inflate(1.0),
                { it !== source && it !== env.castingEntity && it.isPickable && !it.isSpectator },
                block.location.distanceToSqr(position))
            val result = when {
                entity != null && level.worldBorder.isWithinBounds(entity.entity.blockPosition()) ->
                    user.interactOn(entity.entity, hand, entity.location.subtract(entity.entity.position()))
                block.type != HitResult.Type.MISS -> {
                    if (!env.hasEditPermissionsAt(block.blockPos) || !level.worldBorder.isWithinBounds(block.blockPos)
                        || !level.mayInteract(user, block.blockPos)) return
                    user.gameMode.useItemOn(user, level, user.mainHandItem, hand, block)
                }
                else -> InteractionResult.PASS
            }
            if (result == InteractionResult.PASS && !user.mainHandItem.isEmpty) {
                user.gameMode.useItem(user, level, user.mainHandItem, hand)
            }
        }

        private fun returnStack(env: CastingEnvironment, origin: Vec3, stack: ItemStack) {
            val drop = ItemEntity(env.world, origin.x, origin.y, origin.z, stack, 0.0, 0.0, 0.0)
            env.world.addFreshEntity(drop)
        }
    }
}
