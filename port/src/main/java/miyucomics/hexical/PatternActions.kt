package miyucomics.hexical

import at.petrak.hexcasting.api.casting.getInt
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.getPattern
import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.PatternIota
import at.petrak.hexcasting.api.casting.math.EulerPathFinder
import at.petrak.hexcasting.api.casting.math.HexPattern
import at.petrak.hexcasting.api.casting.math.HexSignature
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota

internal object PatternActions {
    fun shuffle(args: List<Iota>): Iota =
        PatternIota(EulerPathFinder.findAltDrawing(args.getPattern(0, 2), args.getInt(1, 2).toLong()))

    fun congruent(args: List<Iota>): Iota = BooleanIota(args.getPattern(0, 2) == args.getPattern(1, 2))

    private fun edges(pattern: HexPattern) = pattern.positions().zipWithNext { a, b -> setOf(a, b) }.toSet()

    fun similar(args: List<Iota>): Iota = BooleanIota(edges(args.getPattern(0, 2)) == edges(args.getPattern(1, 2)))

    private fun directions(pattern: HexPattern) = pattern.signature.runningFold(pattern.orientation) { dir, turn -> dir * turn }

    fun split(args: List<Iota>): Iota = ListIota(directions(args.getPattern(0, 1))
        .map { PatternIota(HexPattern.fromAngleString("", it)) })

    fun join(args: List<Iota>): Iota {
        val pieces = args.getList(0, 1).map {
            (it as? PatternIota)?.pattern ?: throw MishapInvalidIota.of(args[0], 0, "pattern_list")
        }
        val first = pieces.firstOrNull() ?: throw MishapInvalidIota.of(args[0], 0, "pattern_list")
        val builder = HexSignature.Builder(false)
        first.signature.forEach(builder::addAngle)
        var last = directions(first).last()
        for (piece in pieces.drop(1)) {
            builder.addAngle(piece.orientation.angleFrom(last))
            piece.signature.forEach(builder::addAngle)
            last = directions(piece).last()
        }
        return PatternIota(HexPattern(first.orientation, builder.build()))
    }
}
