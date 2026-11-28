package miyucomics.hexical.feature.specklike

import at.petrak.hexcasting.api.addldata.ADIotaHolder
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.getDoubleBetween
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.getPositiveDoubleUnderInclusive
import at.petrak.hexcasting.api.casting.getPositiveInt
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadEntity
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.forge.cap.HexCapabilities
import miyucomics.hexical.HexicalMain
import miyucomics.hexical.feature.pigment.PigmentIota
import miyucomics.hexpose.iotas.DisplayIota
import net.minecraft.advancements.triggers.PlayerTrigger
import net.minecraft.commands.arguments.EntityAnchorArgument
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobCategory
import net.minecraft.world.level.Level
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent
import net.neoforged.neoforge.registries.DeferredRegister
import java.util.function.Supplier

internal object Specks : SpellAction {
    override val argc = 3
    private val types = DeferredRegister.create(Registries.ENTITY_TYPE, HexicalMain.MOD_ID)
    private val triggers = DeferredRegister.create(Registries.TRIGGER_TYPE, HexicalMain.MOD_ID)
    private val discovery = triggers.register("specklike", Supplier(::PlayerTrigger))
    val type = types.register("speck", Supplier {
        EntityType.Builder.of(::Speck, MobCategory.MISC).sized(0.5f, 0.5f).eyeHeight(0.25f)
            .clientTrackingRange(32).updateInterval(1)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.parse("hexical:speck")))
    })

    fun register(bus: IEventBus) {
        types.register(bus)
        triggers.register(bus)
        bus.addListener { event: RegisterCapabilitiesEvent ->
            event.registerEntity(HexCapabilities.Entity.IOTA, type.get()) { speck, _ -> SpeckIota(speck) }
        }
    }

    fun discover(env: CastingEnvironment) {
        (env.castingEntity as? ServerPlayer)?.let { discovery.get().trigger(it) }
    }

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val position = args.getVec3(1, argc)
        env.assertVecInRange(position)
        val rotation = args.getVec3(2, argc)
        val text = args[0].display()
        val spawn = object : RenderedSpell {
            override fun cast(env: CastingEnvironment) = Unit

            override fun cast(env: CastingEnvironment, image: CastingImage): CastingImage? {
                val speck = Speck(type.get(), env.world)
                speck.moveAnchor(position)
                speck.rotateToward(rotation)
                speck.text = text
                if (!env.world.addFreshEntity(speck)) return null
                discover(env)
                return image.copy(stack = image.stack.appended(EntityIota(speck)))
            }
        }
        return SpellAction.Result(spawn, MediaConstants.DUST_UNIT / 100, emptyList())
    }
}

internal enum class SpeckEdit(override val argc: Int) : SpellAction {
    DISMISS(1),
    LIFETIME(2),
    MOVE(2),
    ROTATE(2),
    ROLL(2),
    SIZE(2),
    THICKNESS(2),
    PIGMENT(2);

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val target = args.getEntity(env.world, 0, argc)
        val speck = target as? Specklike ?: throw MishapBadEntity.of(target, "specklike")
        val apply: () -> Unit = when (this) {
            DISMISS -> ({ speck.discard() })
            LIFETIME -> {
                val time = args.getPositiveInt(1, argc)
                fun() { speck.lifetime = time }
            }
            MOVE -> {
                val position = args.getVec3(1, argc)
                env.assertVecInRange(position)
                fun() { speck.moveAnchor(position) }
            }
            ROTATE -> {
                val direction = args.getVec3(1, argc)
                fun() { speck.rotateToward(direction) }
            }
            ROLL -> {
                val angle = args.getDoubleBetween(1, 0.0, 1.0, argc).toFloat() * 360
                fun() { speck.roll = angle }
            }
            SIZE -> {
                val size = args.getPositiveDoubleUnderInclusive(1, 10.0, argc).toFloat()
                fun() { speck.size = size }
            }
            THICKNESS -> {
                val figure = speck as? Figure ?: throw MishapBadEntity.of(speck, "specklike")
                val thickness = args.getPositiveDoubleUnderInclusive(1, 10.0, argc).toFloat()
                fun() { figure.thickness = thickness }
            }
            PIGMENT -> {
                val figure = speck as? Figure ?: throw MishapBadEntity.of(speck, "specklike")
                val pigment = (args[1] as? PigmentIota)?.pigment
                    ?: throw MishapInvalidIota.ofType(args[1], 0, "pigment")
                fun() { figure.pigment = pigment }
            }
        }
        val operation = object : RenderedSpell {
            override fun cast(env: CastingEnvironment) {
                if (!speck.isRemoved) apply()
            }
        }
        return SpellAction.Result(operation, 0, emptyList())
    }
}

internal abstract class Specklike(type: EntityType<out Specklike>, world: Level) : Entity(type, world) {
    var lifetime = -1
    var size: Float
        get() = entityData.get(SIZE)
        set(value) = entityData.set(SIZE, value)
    var roll: Float
        get() = entityData.get(ROLL)
        set(value) = entityData.set(ROLL, value)

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        builder.define(SIZE, 1f)
        builder.define(ROLL, 0f)
    }

    fun moveAnchor(position: Vec3) {
        setPos(position.subtract(0.0, eyeHeight.toDouble(), 0.0))
        needsSync = true
    }

    fun rotateToward(direction: Vec3) {
        lookAt(EntityAnchorArgument.Anchor.FEET, position().add(direction))
        needsSync = true
    }

    override fun tick() {
        super.tick()
        if (level() is ServerLevel && lifetime >= 0 && lifetime-- <= 1) discard()
    }

    override fun hurtServer(world: ServerLevel, source: DamageSource, damage: Float) = false

    override fun readAdditionalSaveData(input: ValueInput) {
        roll = input.getFloatOr("roll", 0f)
        size = input.getFloatOr("size", 1f)
        lifetime = input.getIntOr("lifespan", -1)
    }

    override fun addAdditionalSaveData(output: ValueOutput) {
        output.putFloat("roll", roll)
        output.putFloat("size", size)
        output.putInt("lifespan", lifetime)
    }

    companion object {
        private val SIZE = SynchedEntityData.defineId(Specklike::class.java, EntityDataSerializers.FLOAT)
        private val ROLL = SynchedEntityData.defineId(Specklike::class.java, EntityDataSerializers.FLOAT)
    }
}

internal class Speck(type: EntityType<out Speck>, world: Level) : Specklike(type, world) {
    var text: Component
        get() = entityData.get(TEXT)
        set(value) = entityData.set(TEXT, value)

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(TEXT, Component.empty())
    }

    override fun readAdditionalSaveData(input: ValueInput) {
        super.readAdditionalSaveData(input)
        text = input.read("text", ComponentSerialization.CODEC).orElse(Component.empty())
    }

    override fun addAdditionalSaveData(output: ValueOutput) {
        super.addAdditionalSaveData(output)
        output.store("text", ComponentSerialization.CODEC, text)
    }

    companion object {
        private val TEXT = SynchedEntityData.defineId(Speck::class.java, EntityDataSerializers.COMPONENT)
    }
}

private class SpeckIota(private val speck: Speck) : ADIotaHolder {
    override fun readIota() = DisplayIota(speck.text)
    override fun writeable() = !speck.isRemoved

    override fun writeIota(iota: Iota?, simulate: Boolean): Boolean {
        if (iota == null || !writeable()) return false
        if (!simulate) speck.text = iota.display()
        return true
    }
}
