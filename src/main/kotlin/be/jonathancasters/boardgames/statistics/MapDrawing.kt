package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.people.Initials
import be.jonathancasters.boardgames.people.Person
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

private const val MARGIN_X = 48.0
private const val MARGIN_TOP = 20.0
private const val MARGIN_BOTTOM = 34.0
private const val ROOM = 56.0
private const val MOST_HEIGHT = 210.0

/** In points. Without this, a group that agrees on nearly everything would look divided. */
private const val LEAST_SPREAD = 4.0

/** Fits the taste map in a picture, and keeps names readable when two people have the same taste. */
class MapDrawing(map: TasteMap, nameOf: (Person) -> String) {
    data class Dot(val name: String, val initials: Initials?, val x: Double, val y: Double)
    data class Line(val from: Dot, val to: Dot)

    val width = 340
    val height: Int
    val dots: List<Dot>
    val lines: List<Line>

    init {
        val scaled = scaled(turnedToWidth(map.places), nameOf)
        val apart = generateSequence(scaled, ::pushedApart).elementAt(100)
        val top = apart.minOf { it.y }
        dots = apart.map { it.copy(y = it.y - top + MARGIN_TOP) }
        height = (dots.maxOf { it.y } + MARGIN_BOTTOM).toInt()
        lines = map.lines.map { (from, to) -> Line(dots[map.places.indexOf(from)], dots[map.places.indexOf(to)]) }
    }

    /** Turning the map changes nothing about the distances, so its longest side can lie flat. */
    private fun turnedToWidth(places: List<Place>): List<Place> {
        val middleX = places.map { it.x }.average()
        val middleY = places.map { it.y }.average()
        val angle = atan2(
            2 * places.sumOf { (it.x - middleX) * (it.y - middleY) },
            places.sumOf { (it.x - middleX).pow(2) - (it.y - middleY).pow(2) },
        ) / 2
        return places.map { it.copy(x = it.x * cos(angle) + it.y * sin(angle), y = it.y * cos(angle) - it.x * sin(angle)) }
    }

    private fun scaled(places: List<Place>, nameOf: (Person) -> String): List<Dot> {
        val left = places.minOf { it.x }
        val spreadX = places.maxOf { it.x } - left
        val spreadY = places.maxOf { it.y } - places.minOf { it.y }
        val scale = minOf((width - 2 * MARGIN_X) / spreadX.coerceAtLeast(LEAST_SPREAD), MOST_HEIGHT / spreadY.coerceAtLeast(LEAST_SPREAD))
        return places.map { Dot(nameOf(it.person), it.person.initials, (width - spreadX * scale) / 2 + (it.x - left) * scale, it.y * scale) }
    }

    private fun pushedApart(dots: List<Dot>): List<Dot> = dots.mapIndexed { index, dot ->
        val pushes = dots.withIndex().filter { it.index != index }.mapNotNull { (other, neighbour) ->
            val distance = hypot(dot.x - neighbour.x, dot.y - neighbour.y)
            when {
                distance >= ROOM -> null
                distance < 0.01 -> 0.0 to (if (index > other) 2.0 else -2.0)
                else -> (dot.x - neighbour.x) / distance * (ROOM - distance) / 4 to (dot.y - neighbour.y) / distance * (ROOM - distance) / 4
            }
        }
        dot.copy(x = (dot.x + pushes.sumOf { it.first }).coerceIn(MARGIN_X, width - MARGIN_X), y = dot.y + pushes.sumOf { it.second })
    }
}
