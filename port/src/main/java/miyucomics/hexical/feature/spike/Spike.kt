package miyucomics.hexical.feature.spike

import miyucomics.hexical.HexicalMain
import net.minecraft.core.Direction
import net.minecraft.core.UUIDUtil
import net.minecraft.core.particles.ItemParticleOption
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.registries.Registries
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import java.util.UUID
import kotlin.math.pow

internal class Spike(type: EntityType<out Spike>, level: Level) : Entity(type, level) {
    private var conjurer: UUID? = null
    val face: Direction get() = entityData.get(FACE)
    private var timer: Int
        get() = entityData.get(TIMER)
        set(value) = entityData.set(TIMER, value)

    fun initialize(face: Direction, delay: Int, conjurer: UUID?) {
        this.conjurer = conjurer
        setFace(face)
        timer = -delay
    }

    private fun setFace(face: Direction) {
        entityData.set(FACE, face)
        if (face.axis.isHorizontal) {
            xRot = 0f
            yRot = face.toYRot()
        } else {
            xRot = (-90 * face.stepY).toFloat()
            yRot = 0f
        }
        xRotO = xRot
        yRotO = yRot
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        builder.define(FACE, Direction.DOWN).define(TIMER, 0)
    }

    override fun hurtServer(level: ServerLevel, source: DamageSource, damage: Float) = false

    override fun tick() {
        super.tick()
        val level = level() as? ServerLevel ?: return
        timer++
        if (timer == EMERGE_TICKS) {
            playSound(SoundEvents.GLASS_BREAK, 1f, 1f)
            val owner = conjurer?.let(level::getPlayerByUUID)
            for (target in level.getEntitiesOfClass(LivingEntity::class.java, boundingBox) { !it.isSpectator }) {
                target.push(face.stepX * 0.5, face.stepY * 0.5 + 0.5, face.stepZ * 0.5)
                if (target.isAlive && !target.isInvulnerable) {
                    target.hurtServer(level, level.damageSources().source(DAMAGE, this, owner), 6f)
                }
            }
        }
        if (timer > LIFETIME) {
            level.sendParticles(ItemParticleOption(ParticleTypes.ITEM, Items.AMETHYST_BLOCK), x, y, z, 8,
                0.05, 0.05, 0.05, 0.1)
            level.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.NEUTRAL, 0.25f, 1.5f)
            discard()
        }
    }

    fun animationProgress(): Float {
        val age = timer
        return when {
            age < 0 -> 0f
            age < EMERGE_TICKS -> (age.toFloat() / EMERGE_TICKS).pow(5)
            age < EMERGE_TICKS + STAY_TICKS -> 1f
            else -> ((LIFETIME - age).toFloat() / RETRACT_TICKS).coerceAtLeast(0f)
        }
    }

    override fun readAdditionalSaveData(input: ValueInput) {
        conjurer = input.read("conjurer", UUIDUtil.CODEC).orElse(null)
        timer = input.getIntOr("timer", 0).coerceIn(-200, LIFETIME)
        setFace(Direction.from3DDataValue(input.getIntOr("direction", 0)))
    }

    override fun addAdditionalSaveData(output: ValueOutput) {
        output.putInt("timer", timer)
        output.putInt("direction", face.get3DDataValue())
        conjurer?.let { output.store("conjurer", UUIDUtil.CODEC, it) }
    }

    companion object {
        private const val EMERGE_TICKS = 10
        private const val STAY_TICKS = 10
        private const val RETRACT_TICKS = 20
        private const val LIFETIME = EMERGE_TICKS + STAY_TICKS + RETRACT_TICKS
        private val FACE = SynchedEntityData.defineId(Spike::class.java, EntityDataSerializers.DIRECTION)
        private val TIMER = SynchedEntityData.defineId(Spike::class.java, EntityDataSerializers.INT)
        private val DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, HexicalMain.id("spike"))
    }
}
