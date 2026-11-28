package miyucomics.hexical

import at.petrak.hexcasting.api.HexRegistries
import at.petrak.hexcasting.api.casting.arithmetic.Arithmetic
import at.petrak.hexcasting.api.casting.arithmetic.operator.Operator
import at.petrak.hexcasting.api.casting.arithmetic.operator.OperatorBasic
import at.petrak.hexcasting.api.casting.arithmetic.operator.OperatorBinary
import at.petrak.hexcasting.api.casting.arithmetic.operator.OperatorUnary
import at.petrak.hexcasting.api.casting.arithmetic.predicates.IotaMultiPredicate
import at.petrak.hexcasting.api.casting.arithmetic.predicates.IotaPredicate
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.PatternIota
import at.petrak.hexcasting.api.casting.math.HexAngle
import at.petrak.hexcasting.api.casting.math.HexPattern
import at.petrak.hexcasting.api.casting.math.HexSignature
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.common.casting.arithmetic.operator.nextPositiveIntUnderInclusive
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister

internal class PatternArithmetic : Arithmetic {
    private val numbers = IotaMultiPredicate.pair(
        IotaPredicate.ofType(PatternIota.TYPE), IotaPredicate.ofType(DoubleIota.TYPE)
    )
    private val patterns = IotaMultiPredicate.pair(
        IotaPredicate.ofType(PatternIota.TYPE), IotaPredicate.ofType(PatternIota.TYPE)
    )

    private val operations: Map<HexPattern, Operator> = mapOf(
        Arithmetic.ABS to OperatorUnary(IotaMultiPredicate.all(IotaPredicate.ofType(PatternIota.TYPE))) { input ->
            DoubleIota((pattern(input).signature.count() + 1).toDouble())
        },
        Arithmetic.ADD to OperatorBinary(patterns) { left, right -> PatternIota(join(pattern(left), pattern(right))) },
        Arithmetic.SUB to OperatorBinary(patterns) { left, right ->
            DoubleIota(pattern(right).orientation.angleFrom(pattern(left).orientation).ordinal.toDouble())
        },
        Arithmetic.MUL to rotation(false),
        Arithmetic.DIV to rotation(true),
        Arithmetic.INDEX to slice(false),
        Arithmetic.REMOVE to slice(true)
    )

    override fun opTypes() = operations.keys
    override fun arithName() = "hexical_pattern_manipulation"
    override fun getOperator(pattern: HexPattern) = operations[pattern]

    private fun pattern(iota: Iota) = (iota as PatternIota).pattern

    private fun join(left: HexPattern, right: HexPattern): HexPattern {
        val tip = left.signature.fold(left.orientation) { direction, angle -> direction * angle }
        val angles = HexSignature.Builder(false)
        left.signature.forEach(angles::addAngle)
        angles.addAngle(right.orientation.angleFrom(tip))
        right.signature.forEach(angles::addAngle)
        return HexPattern(left.orientation, angles.build())
    }

    private fun rotation(clockwise: Boolean) = object : OperatorBasic(2, numbers) {
        override fun apply(iotas: Iterable<Iota>, env: CastingEnvironment): Iterable<Iota> {
            val pairs = iotas.iterator()
            val shape = pattern(pairs.next())
            val value = pairs.next() as DoubleIota
            if (!value.double.isFinite()) throw MishapInvalidIota.ofType(value, 0, "double")
            val turn = value.double % 6
            val index = Math.floorMod((if (clockwise) turn else (6 - turn) % 6).toInt(), 6)
            return listOf(PatternIota(HexPattern(shape.orientation * HexAngle.entries[index], shape.signature)))
        }
    }

    private fun slice(tail: Boolean) = object : OperatorBasic(2, numbers) {
        override fun apply(iotas: Iterable<Iota>, env: CastingEnvironment): Iterable<Iota> {
            val pairs = iotas.iterator().withIndex()
            val shape = pattern(pairs.next().value)
            val turns = shape.signature.toList()
            val count = pairs.nextPositiveIntUnderInclusive(turns.size, arity)
            val kept = if (tail) turns.takeLast(count) else turns.take(count)
            val start = if (tail) turns.dropLast(count).fold(shape.orientation) { direction, angle -> direction * angle }
                else shape.orientation
            val angles = HexSignature.Builder(false)
            kept.forEach(angles::addAngle)
            return listOf(PatternIota(HexPattern(start, angles.build())))
        }
    }

    companion object Registration {
        fun register(bus: IEventBus) {
            val registry = DeferredRegister.create(HexRegistries.ARITHMETIC, HexicalMain.MOD_ID)
            registry.register("patterns") { -> PatternArithmetic() }
            registry.register(bus)
        }
    }
}
