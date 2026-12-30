package miyucomics.hexical.feature.magic_missile

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.CircleCastEnv
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.casting.mishaps.MishapBadLocation
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.utils.TreeList
import miyucomics.hexical.HexicalMain
import net.minecraft.core.Direction
import net.minecraft.core.particles.ItemParticleOption
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.world.damagesource.DamageType
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobCategory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.arrow.AbstractArrow
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import java.util.function.Supplier

internal object MagicMissile : SpellAction {
    override val argc = 2
    private val id = Identifier.parse("hexical:magic_missile")
    private val entities = DeferredRegister.create(Registries.ENTITY_TYPE, HexicalMain.MOD_ID)
    val entityType = entities.register("magic_missile", Supplier {
        EntityType.Builder.of(::MagicMissileEntity, MobCategory.MISC).sized(0.5f, 0.5f)
            .clientTrackingRange(4).updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE, id))
    })

    fun register(bus: IEventBus) = entities.register(bus)

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val relative = args.getVec3(0, argc)
        val basis = basis(env)
        val destination = basis.origin.add(basis.forward.cross(basis.up).normalize().scale(relative.x))
            .add(basis.up.scale(relative.y)).add(basis.forward.scale(relative.z))
        env.assertVecInRange(destination)
        val motion = args.getVec3(1, argc)
        if (!motion.x.isFinite() || !motion.y.isFinite() || !motion.z.isFinite()) {
            throw MishapBadLocation(destination)
        }
        return SpellAction.Result(Launch(destination, motion), MediaConstants.DUST_UNIT,
            listOf(ParticleSpray.cloud(destination, 1.0)))
    }

    private fun basis(env: CastingEnvironment): Basis {
        if (env is CircleCastEnv) {
            val impetus = env.impetus ?: throw MissingAxis()
            val direction = impetus.startDirection
            val up = if (direction.axis == Direction.Axis.Y) Direction.NORTH else Direction.UP
            return Basis(Vec3.atCenterOf(impetus.blockPos), Vec3.atLowerCornerOf(direction.unitVec3i),
                Vec3.atLowerCornerOf(up.unitVec3i))
        }

        val caster = env.castingEntity ?: throw MissingAxis()
        val pitch = (-caster.xRot + 90) * Mth.DEG_TO_RAD
        val yaw = -caster.yHeadRot * Mth.DEG_TO_RAD
        val cosPitch = Mth.cos(pitch.toDouble()).toDouble()
        val up = Vec3(Mth.sin(yaw.toDouble()).toDouble() * cosPitch, Mth.sin(pitch.toDouble()).toDouble(),
            Mth.cos(yaw.toDouble()).toDouble() * cosPitch)
        return Basis(caster.eyePosition, caster.lookAngle, up)
    }

    private data class Basis(val origin: Vec3, val forward: Vec3, val up: Vec3)

    private data class Launch(val position: Vec3, val velocity: Vec3) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val missile = MagicMissileEntity(entityType.get(), env.world)
            missile.setPos(position)
            missile.owner = env.castingEntity
            if (!env.world.addFreshEntity(missile)) return
            missile.tick()
            if (!missile.isRemoved) missile.deltaMovement = velocity
        }
    }

    private class MissingAxis : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(DyeColor.RED)
        override fun particleSpray(env: CastingEnvironment) = ParticleSpray.burst(env.mishapSprayPos(), 1.0)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context) = error("hexical:magic_missile_coordinates")
        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>) = stack
    }
}

internal class MagicMissileEntity(type: EntityType<out MagicMissileEntity>, world: Level) : AbstractArrow(type, world) {
    private var age = 0

    override fun tick() {
        super.tick()
        if (level() is ServerLevel && (++age > 200 || isInGround)) shatter()
    }

    override fun onHitBlock(hit: BlockHitResult) = shatter()

    override fun onHitEntity(hit: EntityHitResult) {
        val world = level() as? ServerLevel ?: return
        val target = hit.entity
        val damage = world.damageSources().source(DAMAGE, this, getOwner())
        target.hurtServer(world, damage, 2f)
        val motion = deltaMovement
        target.deltaMovement = Vec3(motion.x, 0.0, motion.z).normalize().scale(0.6).add(0.0, 0.1, 0.0)
        target.needsSync = true
        shatter()
    }

    private fun shatter() {
        val world = level() as? ServerLevel ?: return
        if (isRemoved) return
        world.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.NEUTRAL, 0.25f, 1.5f)
        world.sendParticles(ItemParticleOption(ParticleTypes.ITEM, Items.AMETHYST_BLOCK), x, y, z, 8,
            0.03, 0.03, 0.03, 0.05)
        discard()
    }

    override fun getDefaultGravity() = 0.0
    override fun getWaterInertia() = 1.0f
    override fun getDefaultPickupItem(): ItemStack = ItemStack.EMPTY
    override fun tryPickup(player: Player) = false

    override fun addAdditionalSaveData(output: ValueOutput) {
        super.addAdditionalSaveData(output)
        output.putInt("missile_age", age)
    }

    override fun readAdditionalSaveData(input: ValueInput) {
        super.readAdditionalSaveData(input)
        age = input.getIntOr("missile_age", 0).coerceIn(0, 200)
    }

    companion object {
        private val DAMAGE: ResourceKey<DamageType> =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.parse("hexical:magic_missile"))
    }
}
