package miyucomics.hexical.feature.dda

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getPositiveIntUnderInclusive
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import kotlin.math.abs
import kotlin.math.floor
import net.minecraft.world.phys.Vec3

object Spelunking : ConstMediaAction {
    override val argc = 3
    private const val MAX_LENGTH = (IotaType.MAX_SERIALIZATION_TOTAL - 4) / 2
    private const val MAX_CENTER = 4_503_599_627_370_496.0 - MAX_LENGTH

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val start = args.getVec3(0, argc)
        if (!withinCenterRange(start)) throw MishapInvalidIota.ofType(args[0], 2, "vector")
        val vector = args.getVec3(1, argc)
        val largest = maxOf(abs(vector.x), abs(vector.y), abs(vector.z))
        if (!largest.isFinite()) throw MishapInvalidIota.ofType(args[1], 1, "vector")
        if (largest < 1e-5 && vector.length() < 1e-5) return listOf(ListIota(emptyList()), ListIota(emptyList()))

        val count = args.getPositiveIntUnderInclusive(2, MAX_LENGTH, argc)
        val direction = Vec3(vector.x / largest, vector.y / largest, vector.z / largest)
        val x = Axis(start.x, direction.x)
        val y = Axis(start.y, direction.y)
        val z = Axis(start.z, direction.z)
        val cells = ArrayList<Iota>(count)
        val faces = ArrayList<Iota>(count)
        repeat(count) {
            val normal = when {
                x.distance < y.distance && x.distance < z.distance -> Vec3(x.advance(), 0.0, 0.0)
                y.distance < z.distance -> Vec3(0.0, y.advance(), 0.0)
                else -> Vec3(0.0, 0.0, z.advance())
            }
            cells.add(Vec3Iota(Vec3(x.cell + 0.5, y.cell + 0.5, z.cell + 0.5)))
            faces.add(Vec3Iota(normal))
        }
        return listOf(ListIota(cells), ListIota(faces))
    }

    private fun withinCenterRange(vector: Vec3) =
        abs(vector.x) < MAX_CENTER && abs(vector.y) < MAX_CENTER && abs(vector.z) < MAX_CENTER

    private class Axis(origin: Double, direction: Double) {
        var cell = floor(origin)
            private set
        private val step = if (direction > 0) 1.0 else -1.0
        private val interval = abs(1 / direction)
        var distance = when {
            direction > 0 -> (cell + 1 - origin) / direction
            direction < 0 -> (origin - cell) / -direction
            else -> Double.POSITIVE_INFINITY
        }
            private set

        fun advance(): Double {
            cell += step
            distance += interval
            return -step
        }
    }
}
