package com.trovelab.puddingdock.core

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min


class DockLayout private constructor(
    val inset: Double,
    val cells: List<Double>,
    val lenses: List<Double>,
    val unit: Double,
) {
    val centers: List<Double> = buildList {
        var start = inset
        for (cell in cells) {
            add(start + cell / 2.0)
            start += cell
        }
    }

    val lastIndex: Int get() = cells.size - 1

    fun cellStart(index: Int): Double = centers[index] - cells[index] / 2.0

    /** Distance between two adjacent centers; clamps to the nearest pair when out of range. */
    fun pitchAt(position: Double): Double {
        if (lastIndex < 1) {
            return cells.firstOrNull() ?: 1.0
        }
        val index = floor(position).toInt().coerceIn(0, lastIndex - 1)
        return centers[index + 1] - centers[index]
    }

    fun centerAt(position: Double): Double {
        if (cells.isEmpty()) {
            return 0.0
        }
        if (lastIndex < 1) {
            return centers[0] + position * pitchAt(0.0)
        }
        val index = floor(position).toInt().coerceIn(0, lastIndex - 1)
        return centers[index] + (position - index) * pitchAt(position)
    }

    fun lensAt(position: Double): Double {
        if (cells.isEmpty()) {
            return 0.0
        }
        val clamped = position.coerceIn(0.0, lastIndex.toDouble())
        val index = floor(clamped).toInt()
        if (index >= lastIndex) {
            return lenses[lastIndex]
        }
        val fraction = clamped - index
        return lenses[index] + (lenses[index + 1] - lenses[index]) * fraction
    }

    /** Which cell [dx] falls into; clamps to the nearest end past either edge. */
    fun indexAt(dx: Double): Int {
        var end = inset
        for (index in 0 until lastIndex) {
            end += cells[index]
            if (dx < end) {
                return index
            }
        }
        return max(lastIndex, 0)
    }

    /** Position of [dx] in destination coordinates: integers at centers, linear between centers. */
    fun positionOf(dx: Double): Double {
        if (cells.isEmpty()) {
            return 0.0
        }
        var index = 0
        while (index < lastIndex - 1 && dx > centers[index + 1]) {
            index++
        }
        return index + (dx - centers[index]) / pitchAt(index.toDouble())
    }

    class LensRect(
        var left: Double,
        var top: Double,
        var width: Double,
        var height: Double,
    )

    fun lensRect(
        position: Double,
        stretch: Double,
        height: Double,
        lift: Double,
    ): LensRect = lensRect(
        position = position,
        stretch = stretch,
        height = height,
        lift = lift,
        out = LensRect(0.0, 0.0, 0.0, 0.0),
    )

    /** Fills [out] so animated lens geometry can reuse one instance per frame. */
    fun lensRect(
        position: Double,
        stretch: Double,
        height: Double,
        lift: Double,
        out: LensRect,
    ): LensRect {
        val growth = LENS_GROWTH * unit * 2.0 * lift
        val width = (lensAt(position) + growth) * (1.0 + stretch)
        val lensHeight = (height + growth) * (1.0 - stretch * JELLY_ASPECT)
        out.left = centerAt(position) - width / 2.0
        out.top = (height - lensHeight) / 2.0
        out.width = width
        out.height = lensHeight
        return out
    }

    companion object {
        const val BAR_PADDING = 4.0
        const val MAX_ITEM_EXTENT = 86.0
        const val MIN_CELL = 54.0
        const val TITLE_ROOM = 12.0
        const val CROWDED_OVERLAP = 8.25
        const val MIN_FOUR_LENS = 94.0
        const val FULL_WIDTH_COUNT = 5
        const val WIDEST_PHONE = 440.0
        const val ICON_SIZE = 28.0
        const val LABEL_INSET = 2.0
        const val LENS_GROWTH = 8.0
        const val JELLY_ASPECT = 1.4

        fun even(span: Double, count: Int, lens: Double, unit: Double = 1.0): DockLayout {
            if (count <= 1) {
                return DockLayout(
                    inset = BAR_PADDING * unit,
                    cells = if (count == 1) {
                        listOf(max(span - BAR_PADDING * unit * 2, 0.0))
                    } else {
                        emptyList()
                    },
                    lenses = if (count == 1) listOf(span) else emptyList(),
                    unit = unit,
                )
            }
            val overlap = (lens * count - span) / (count - 1)
            return DockLayout(
                inset = overlap / 2.0,
                cells = List(count) { max(lens - overlap, 0.0) },
                lenses = List(count) { lens },
                unit = unit,
            )
        }

        /**
         * When every destination fits, cells are distributed proportionally to
         * their rooms. Otherwise the same amount is subtracted from each room
         * (the UIKit approach), with [overlap] between lenses.
         */
        fun titled(
            span: Double,
            rooms: List<Double>,
            overlap: Double,
            unit: Double = 1.0,
        ): DockLayout {
            val room = max(span - overlap, 0.0)
            val total = rooms.sum()
            val cells = if (total <= room) {
                rooms.map { it * room / total }
            } else {
                squeeze(rooms, room, unit)
            }
            return DockLayout(
                inset = overlap / 2.0,
                cells = cells,
                lenses = cells.map { it + overlap },
                unit = unit,
            )
        }

        private fun squeeze(rooms: List<Double>, room: Double, unit: Double): List<Double> {
            val floor = min(room / rooms.size, (ICON_SIZE + LABEL_INSET * 2) * unit)
            val wide = rooms.sortedDescending()
            var cut = 0.0
            var taken = 0.0
            for (count in 1..wide.size) {
                taken += wide[count - 1]
                cut = (taken - (room - (wide.size - count) * floor)) / count
                if (count == wide.size || wide[count] - cut <= floor) {
                    break
                }
            }
            return rooms.map { max(it - cut, floor) }
        }

        private data class Spread(
            val rest: Double,
            val reach: Double,
            val most: Double,
            val loose: Double,
            val slack: Double,
        )

        private val fiveSpread = Spread(
            rest = 8.25,
            reach = 34.0,
            most = 20.0,
            loose = 22.0,
            slack = 78.0,
        )

        private fun fourSpread(shortTitles: Boolean) = Spread(
            rest = if (shortTitles) 40.0 / 3.0 else 28.0 / 3.0,
            reach = 40.0,
            most = 22.0,
            loose = 28.0,
            slack = 82.0,
        )

        /** `_dockLayout`: even share for few destinations; four or more replicate the iOS layout based on title width. */
        fun compute(span: Double, titles: List<Double>, unit: Double = 1.0): DockLayout {
            val count = titles.size
            if (count <= 3) {
                return even(
                    span = span,
                    count = count,
                    lens = (span + BAR_PADDING * unit * 2 * (count - 1)) / max(count, 1),
                    unit = unit,
                )
            }
            val widest = titles.maxOrNull() ?: 0.0
            val rooms = titles.map { max(MIN_CELL * unit, it + TITLE_ROOM * unit) }
            val shortTitles = widest + TITLE_ROOM * unit <= MIN_CELL * unit
            val spread = if (count == 4) fourSpread(shortTitles) else fiveSpread
            val wanted = rooms.sum()
            if (span < wanted + spread.slack * unit) {
                return titled(span, rooms, CROWDED_OVERLAP * unit, unit)
            }
            val lens = max(
                (span + spread.rest * unit * (count - 1)) / count,
                widest + spread.reach * unit,
            )
            if ((lens * count - span) / (count - 1) > spread.most * unit) {
                return titled(span, rooms, spread.loose * unit, unit)
            }
            return even(
                span = span,
                count = count,
                lens = if (count == 4 && shortTitles) {
                    max(lens, MIN_FOUR_LENS * unit)
                } else {
                    lens
                },
                unit = unit,
            )
        }
    }
}
