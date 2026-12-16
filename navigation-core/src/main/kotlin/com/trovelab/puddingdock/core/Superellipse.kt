package com.trovelab.puddingdock.core

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan


interface SuperellipsePathSink {
    fun reset()
    fun moveTo(x: Float, y: Float)
    fun lineTo(x: Float, y: Float)
    fun cubicTo(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        x3: Float,
        y3: Float,
    )

    fun close()
}

/**
 * Kotlin port of Flutter's [RSuperellipse] (Impeller's
 * `round_superellipse_param.cc`), covering only the equal-corner-radius case
 * used by `AppShape.full`.
 *
 * The bar, selection lens, and icon backing all use this equal-radius
 * superellipse shape, so the corners are neither plain rounded corners nor a
 * stadium.
 *
 * The original builds each octant from two rational quadratic (conic) segments
 * and one circular arc. Here the conics are subdivided exactly, lifted to
 * cubic Beziers in homogeneous coordinates, then lowered to ordinary cubics
 * for the path sink; the error is far below one pixel.
 */
fun rSuperellipsePath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    radius: Float,
    sink: SuperellipsePathSink,
) {
    sink.reset()
    val width = right - left
    val height = bottom - top
    if (width <= 0f || height <= 0f) {
        return
    }
    // Impeller's RoundingRadii::Scaled: with equal corner radii, shrink all
    // four consistently so any two radii on an edge never exceed its length.
    // AppShape.full's 1000 therefore collapses to half the shortest side,
    // which is what makes a wide bar a capsule instead of a pointed ellipse.
    val maxRadius = min(width, height) / 2.0
    // Floor the radius at 0: negative values would turn the path inside out
    // instead of degrading to a plain rectangle.
    val scaledRadius = min(radius.toDouble(), maxRadius).coerceAtLeast(0.0)
    val center = V((left + right) / 2.0, (top + bottom) / 2.0)
    val corner = V(right.toDouble(), top.toDouble())
    val quadrant = computeQuadrant(
        center = center,
        corner = corner,
        radiusX = scaledRadius,
        radiusY = scaledRadius,
        fallbackSignX = -1.0,
        fallbackSignY = 1.0,
    )

    val start = V(
        quadrant.offset.x + quadrant.signedScale.x * (quadrant.top.offset.x + 0.0),
        quadrant.offset.y + quadrant.signedScale.y * (quadrant.top.offset.y + quadrant.top.seA),
    )

    val builder = SuperellipseBuilder(sink)
    builder.moveTo(start)
    builder.addQuadrant(quadrant, reverse = false, scaleSignX = 1.0, scaleSignY = 1.0)
    builder.addQuadrant(quadrant, reverse = true, scaleSignX = 1.0, scaleSignY = -1.0)
    builder.addQuadrant(quadrant, reverse = false, scaleSignX = -1.0, scaleSignY = -1.0)
    builder.addQuadrant(quadrant, reverse = true, scaleSignX = -1.0, scaleSignY = 1.0)
    builder.lineTo(start)
    sink.close()
}

// ---------------------------------------------------------------------------
// Impeller parameter structures
// ---------------------------------------------------------------------------

private const val GAP_FACTOR = 0.29289321881 // 1 - cos(pi/4)
private const val EPSILON = 1e-9

private data class V(val x: Double, val y: Double) {
    operator fun plus(other: V) = V(x + other.x, y + other.y)
    operator fun minus(other: V) = V(x - other.x, y - other.y)
    operator fun times(scale: Double) = V(x * scale, y * scale)
    fun dot(other: V) = x * other.x + y * other.y
    fun cross(other: V) = x * other.y - y * other.x
    fun length() = sqrt(x * x + y * y)
    fun normalized(): V {
        val length = length()
        return if (length == 0.0) V(0.0, 0.0) else V(x / length, y / length)
    }
    fun rotate(angle: Double): V {
        val c = cos(angle)
        val s = sin(angle)
        return V(x * c - y * s, x * s + y * c)
    }
    fun angleTo(other: V) = atan2(cross(other), dot(other))
}

private class Octant(
    val offset: V,
    val seA: Double,
    val seN: Double,
    val circleStart: V,
    val circleCenter: V,
    val circleMaxAngle: Double,
)

private class Quadrant(
    val offset: V,
    val signedScale: V,
    val top: Octant,
    val right: Octant,
)

// ---------------------------------------------------------------------------
// Lookup table and parameter computation
// ---------------------------------------------------------------------------

// Each row is {n, k_xJ}, where k_xJ = 1 / (1 - xJ / a).
private val PRECOMPUTED_VARIABLES = arrayOf(
    doubleArrayOf(2.00000000, 1.13276676), // ratio 2.00
    doubleArrayOf(2.18349805, 1.20311921), // ratio 2.10
    doubleArrayOf(2.33888662, 1.28698796), // ratio 2.20
    doubleArrayOf(2.48660575, 1.36351941), // ratio 2.30
    doubleArrayOf(2.62226596, 1.44717976), // ratio 2.40
    doubleArrayOf(2.75148990, 1.53385819), // ratio 2.50
    doubleArrayOf(3.36298265, 1.98288283), // ratio 3.00
    doubleArrayOf(4.08649929, 2.23811846), // ratio 3.50
    doubleArrayOf(4.85481134, 2.47563463), // ratio 4.00
    doubleArrayOf(5.62945551, 2.72948597), // ratio 4.50
    doubleArrayOf(6.43023796, 2.98020421), // ratio 5.00
)
private const val MIN_RATIO = 2.0
private const val FIRST_STEP_INVERSE = 10.0
private const val FIRST_MAX_RATIO = 2.5
private const val FIRST_NUM_RECORDS = 6.0
private const val SECOND_STEP_INVERSE = 2.0
private const val SECOND_MAX_RATIO = 5.0
private const val THIRD_N_SLOPE = 1.559599389
private const val THIRD_KXJ_SLOPE = 0.522807185

// Kept at file scope: the table is immutable, and this path is rebuilt for
// moving shapes every frame.
private val BEZIER_FACTORS = arrayOf(
    doubleArrayOf(0.7078, 8.3194), // n = 2
    doubleArrayOf(0.7895, 2.4523), // n = 3
    doubleArrayOf(0.8379, 1.8528), // n = 4
    doubleArrayOf(0.8701, 1.6891), // n = 5
    doubleArrayOf(0.8932, 1.5806), // n = 6
    doubleArrayOf(0.9107, 1.5043), // n = 7
    doubleArrayOf(0.9244, 1.4470), // n = 8
    doubleArrayOf(0.9355, 1.4037), // n = 9
    doubleArrayOf(0.9448, 1.3701), // n = 10
    doubleArrayOf(0.9526, 1.3431), // n = 11
    doubleArrayOf(0.9594, 1.3212), // n = 12
    doubleArrayOf(0.9653, 1.3032), // n = 13
    doubleArrayOf(0.9705, 1.2880), // n = 14
)

/** Returns (n, xJ / a). */
private fun computeNAndXj(ratioIn: Double): DoubleArray {
    if (ratioIn > SECOND_MAX_RATIO) {
        val ratio = ratioIn - SECOND_MAX_RATIO
        val last = PRECOMPUTED_VARIABLES.last()
        val n = THIRD_N_SLOPE * ratio + last[0]
        val kXj = THIRD_KXJ_SLOPE * ratio + last[1]
        return doubleArrayOf(n, 1.0 - 1.0 / kXj)
    }
    val ratio = ratioIn.coerceIn(MIN_RATIO, SECOND_MAX_RATIO)
    val steps = if (ratio < FIRST_MAX_RATIO) {
        (ratio - MIN_RATIO) * FIRST_STEP_INVERSE
    } else {
        (ratio - FIRST_MAX_RATIO) * SECOND_STEP_INVERSE + FIRST_NUM_RECORDS - 1
    }
    val left = floor(steps).toInt().coerceIn(0, PRECOMPUTED_VARIABLES.size - 2)
    val frac = steps - left
    val n = (1.0 - frac) * PRECOMPUTED_VARIABLES[left][0] +
        frac * PRECOMPUTED_VARIABLES[left + 1][0]
    val kXj = (1.0 - frac) * PRECOMPUTED_VARIABLES[left][1] +
        frac * PRECOMPUTED_VARIABLES[left + 1][1]
    return doubleArrayOf(n, 1.0 - 1.0 / kXj)
}

private fun computeOctant(center: V, a: Double, radius: Double): Octant {
    if (radius <= 1e-4 || a <= EPSILON) {
        return Octant(
            offset = center,
            seA = a,
            seN = 0.0,
            circleStart = V(a, a),
            circleCenter = V(a, a),
            circleMaxAngle = 0.0,
        )
    }
    val ratio = a * 2.0 / radius
    val gap = GAP_FACTOR * radius
    val precomputed = computeNAndXj(ratio)
    val n = precomputed[0]
    val xjOverA = precomputed[1]
    val xj = xjOverA * a
    val yj = (1.0 - xjOverA.pow(n)).pow(1.0 / n) * a
    val tanPhiJ = (xj / yj).pow(n - 1.0)
    val d = (xj - tanPhiJ * yj) / (1.0 - tanPhiJ)
    val radiusCircle = (a - d - gap) * sqrt(2.0)

    val pointM = V(a - gap, a - gap)
    val pointJ = V(xj, yj)
    val circleCenter = findCircleCenter(pointJ, pointM, radiusCircle)
    val circleMaxAngle = (pointM - circleCenter).angleTo(pointJ - circleCenter)

    return Octant(
        offset = center,
        seA = a,
        seN = n,
        circleStart = pointJ,
        circleCenter = circleCenter,
        circleMaxAngle = circleMaxAngle,
    )
}

private fun computeQuadrant(
    center: V,
    corner: V,
    radiusX: Double,
    radiusY: Double,
    fallbackSignX: Double,
    fallbackSignY: Double,
): Quadrant {
    val cornerVector = corner - center
    val radii = V(
        min(abs(radiusX), abs(cornerVector.x)),
        min(abs(radiusY), abs(cornerVector.y)),
    )
    val normRadius = min(radii.x, radii.y)
    val forwardScale = if (normRadius == 0.0) {
        V(1.0, 1.0)
    } else {
        V(radii.x / normRadius, radii.y / normRadius)
    }
    val normHalfSize = V(
        abs(cornerVector.x) / forwardScale.x,
        abs(cornerVector.y) / forwardScale.y,
    )
    val signedScale = V(
        if (normHalfSize.x == 0.0) fallbackSignX else cornerVector.x / normHalfSize.x,
        if (normHalfSize.y == 0.0) fallbackSignY else cornerVector.y / normHalfSize.y,
    )
    val c = normHalfSize.x - normHalfSize.y
    return Quadrant(
        offset = center,
        signedScale = signedScale,
        top = computeOctant(V(0.0, -c), normHalfSize.x, normRadius),
        right = computeOctant(V(c, 0.0), normHalfSize.y, normRadius),
    )
}

private fun findCircleCenter(a: V, b: V, radius: Double): V {
    val aToB = b - a
    val m = (a + b) * 0.5
    val cToM = V(-aToB.y, aToB.x)
    val distanceAm = aToB.length() / 2.0
    val squared = radius * radius - distanceAm * distanceAm
    val distanceCm = sqrt(max(squared, 0.0))
    return m - cToM.normalized() * distanceCm
}

// ---------------------------------------------------------------------------
// Bezier construction
// ---------------------------------------------------------------------------

private fun superellipseBezierFactors(
    nIn: Double,
    xjOverA: Double,
    yjOverA: Double,
    out: DoubleArray,
) {
    val table = BEZIER_FACTORS
    val minN = 2.0
    val step = 1.0
    val maxN = minN + (table.size - 1) * step
    val n = min(nIn, maxN)
    val steps = ((n - minN) / step).coerceIn(0.0, (table.size - 1).toDouble())
    val left = floor(steps).toInt().coerceIn(0, table.size - 2)
    val frac = steps - left
    val weight1 = (1.0 - frac) * table[left][0] + frac * table[left + 1][0] * sqrt(n)
    val weight2 = (1.0 - frac) * table[left][1] + frac * table[left + 1][1] * xjOverA
    val yProportion = sqrt(n)
    val yhOverA = (1.0 * yProportion + yjOverA) / (yProportion + 1.0)
    out[0] = weight1
    out[1] = weight2
    out[2] = yhOverA
}

private fun intersection(p1: V, k1: Double, p2: V, k2: Double): V {
    if (abs(k1 - k2) < EPSILON) {
        return (p1 + p2) * 0.5
    }
    val x = (k1 * p1.x - k2 * p2.x + p2.y - p1.y) / (k1 - k2)
    val y = k1 * (x - p1.x) + p1.y
    return V(x, y)
}

private const val CUBIC_STRIDE = 8

// One octant is two conics (four cubics each) plus the circular arc cubic.
private const val MAX_OCTANT_CUBICS = 9

/**
 * Subdivides a rational quadratic conic and writes the resulting ordinary
 * cubics directly into [out]. Keeping the subdivision in primitive doubles
 * avoids the temporary HPoint, Cubic, Pair and List objects that dominated
 * path construction for a moving lens.
 *
 * A depth of 2 emits four cubics. Each entry uses [CUBIC_STRIDE] doubles:
 * p0.x, p0.y, c1.x, c1.y, c2.x, c2.y, p3.x, p3.y.
 *
 * @return the offset immediately after the last written cubic.
 */
private fun conicCubicsInto(
    h0x: Double,
    h0y: Double,
    h0w: Double,
    h1x: Double,
    h1y: Double,
    h1w: Double,
    h2x: Double,
    h2y: Double,
    h2w: Double,
    depth: Int,
    out: DoubleArray,
    offset: Int,
): Int {
    if (depth == 0) {
        val p0x = h0x / h0w
        val p0y = h0y / h0w
        val p1x = h1x / h1w
        val p1y = h1y / h1w
        val p2x = h2x / h2w
        val p2y = h2y / h2w
        val weight = h1w / sqrt(h0w * h2w)
        val factor = if (abs(weight - 1.0) < 1e-9) {
            2.0 / 3.0
        } else {
            2.0 * weight / (1.0 + 2.0 * weight)
        }
        out[offset] = p0x
        out[offset + 1] = p0y
        out[offset + 2] = p0x + (p1x - p0x) * factor
        out[offset + 3] = p0y + (p1y - p0y) * factor
        out[offset + 4] = p2x + (p1x - p2x) * factor
        out[offset + 5] = p2y + (p1y - p2y) * factor
        out[offset + 6] = p2x
        out[offset + 7] = p2y
        return offset + CUBIC_STRIDE
    }

    val h01x = h0x + (h1x - h0x) * 0.5
    val h01y = h0y + (h1y - h0y) * 0.5
    val h01w = h0w + (h1w - h0w) * 0.5
    val h12x = h1x + (h2x - h1x) * 0.5
    val h12y = h1y + (h2y - h1y) * 0.5
    val h12w = h1w + (h2w - h1w) * 0.5
    val h012x = h01x + (h12x - h01x) * 0.5
    val h012y = h01y + (h12y - h01y) * 0.5
    val h012w = h01w + (h12w - h01w) * 0.5

    val next = conicCubicsInto(
        h0x, h0y, h0w,
        h01x, h01y, h01w,
        h012x, h012y, h012w,
        depth - 1,
        out,
        offset,
    )
    return conicCubicsInto(
        h012x, h012y, h012w,
        h12x, h12y, h12w,
        h2x, h2y, h2w,
        depth - 1,
        out,
        next,
    )
}

private fun octantCubicsInto(
    octant: Octant,
    out: DoubleArray,
    factors: DoubleArray,
): Int {
    if (octant.seN < 2.0) {
        return 0
    }
    val a = octant.seA
    val pointA = V(0.0, a)
    val pointJ = octant.circleStart
    superellipseBezierFactors(
        nIn = octant.seN,
        xjOverA = pointJ.x / a,
        yjOverA = pointJ.y / a,
        out = factors,
    )
    val weight1 = factors[0]
    val weight2 = factors[1]
    val yhOverA = factors[2]
    val pointH = V(
        (1.0 - yhOverA.pow(octant.seN)).pow(1.0 / octant.seN) * a,
        yhOverA * a,
    )
    val kA = 0.0
    val kJ = -(pointJ.x / pointJ.y).pow(octant.seN - 1.0)
    val kH = -(pointH.x / pointH.y).pow(octant.seN - 1.0)
    val controlAH = intersection(pointA, kA, pointH, kH)
    val controlHJ = intersection(pointH, kH, pointJ, kJ)

    var offset = conicCubicsInto(
        pointA.x, pointA.y, 1.0,
        controlAH.x * weight1, controlAH.y * weight1, weight1,
        pointH.x, pointH.y, 1.0,
        depth = 2,
        out = out,
        offset = 0,
    )
    offset = conicCubicsInto(
        pointH.x, pointH.y, 1.0,
        controlHJ.x * weight2, controlHJ.y * weight2, weight2,
        pointJ.x, pointJ.y, 1.0,
        depth = 2,
        out = out,
        offset = offset,
    )

    val startVector = pointJ - octant.circleCenter
    val endVector = startVector.rotate(-octant.circleMaxAngle)
    val circleEnd = octant.circleCenter + endVector
    val startTangent = V(startVector.y, -startVector.x).normalized()
    val endTangent = V(-endVector.y, endVector.x).normalized()
    val bezierFactor = tan(octant.circleMaxAngle / 4.0) * 4.0 / 3.0
    val circleRadius = startVector.length()
    val tangentLength = bezierFactor * circleRadius

    out[offset] = pointJ.x
    out[offset + 1] = pointJ.y
    out[offset + 2] = pointJ.x + startTangent.x * tangentLength
    out[offset + 3] = pointJ.y + startTangent.y * tangentLength
    out[offset + 4] = circleEnd.x + endTangent.x * tangentLength
    out[offset + 5] = circleEnd.y + endTangent.y * tangentLength
    out[offset + 6] = circleEnd.x
    out[offset + 7] = circleEnd.y
    return offset + CUBIC_STRIDE
}

private class SuperellipseBuilder(private val sink: SuperellipsePathSink) {
    private val cubicBuffer = DoubleArray(MAX_OCTANT_CUBICS * CUBIC_STRIDE)
    private val factorBuffer = DoubleArray(3)
    private var hasCurrent = false
    private var lastX = 0.0
    private var lastY = 0.0

    fun moveTo(point: V) {
        moveTo(point.x, point.y)
    }

    fun moveTo(x: Double, y: Double) {
        sink.moveTo(x.toFloat(), y.toFloat())
        lastX = x
        lastY = y
        hasCurrent = true
    }

    fun lineTo(point: V) {
        lineTo(point.x, point.y)
    }

    fun lineTo(x: Double, y: Double) {
        sink.lineTo(x.toFloat(), y.toFloat())
        lastX = x
        lastY = y
        hasCurrent = true
    }

    fun addQuadrant(
        quadrant: Quadrant,
        reverse: Boolean,
        scaleSignX: Double,
        scaleSignY: Double,
    ) {
        val scaleX = quadrant.signedScale.x * scaleSignX
        val scaleY = quadrant.signedScale.y * scaleSignY

        if (quadrant.top.seN < 2.0 || quadrant.right.seN < 2.0) {
            addRectangularQuadrant(quadrant, reverse, scaleX, scaleY)
            return
        }

        // C++ order: forward draws top (not flipped) then right (flipped);
        // reverse draws right (not flipped) then top (flipped).
        if (!reverse) {
            addOctant(
                quadrant.top,
                flip = false,
                reverseCubics = false,
                scaleX = scaleX,
                scaleY = scaleY,
                quadrantOffset = quadrant.offset,
            )
            addOctant(
                quadrant.right,
                flip = true,
                reverseCubics = true,
                scaleX = scaleX,
                scaleY = scaleY,
                quadrantOffset = quadrant.offset,
            )
        } else {
            addOctant(
                quadrant.right,
                flip = true,
                reverseCubics = false,
                scaleX = scaleX,
                scaleY = scaleY,
                quadrantOffset = quadrant.offset,
            )
            addOctant(
                quadrant.top,
                flip = false,
                reverseCubics = true,
                scaleX = scaleX,
                scaleY = scaleY,
                quadrantOffset = quadrant.offset,
            )
        }
    }

    private fun addOctant(
        octant: Octant,
        flip: Boolean,
        reverseCubics: Boolean,
        scaleX: Double,
        scaleY: Double,
        quadrantOffset: V,
    ) {
        val count = octantCubicsInto(octant, cubicBuffer, factorBuffer) / CUBIC_STRIDE
        if (count == 0) {
            return
        }

        val firstIndex = if (reverseCubics) {
            (count - 1) * CUBIC_STRIDE + 6
        } else {
            0
        }
        var firstX = cubicBuffer[firstIndex]
        var firstY = cubicBuffer[firstIndex + 1]
        if (flip) {
            val tmp = firstX
            firstX = firstY
            firstY = tmp
        }
        firstX = (firstX + octant.offset.x) * scaleX + quadrantOffset.x
        firstY = (firstY + octant.offset.y) * scaleY + quadrantOffset.y
        if (!hasCurrent) {
            moveTo(firstX, firstY)
        } else {
            val dx = firstX - lastX
            val dy = firstY - lastY
            if (sqrt(dx * dx + dy * dy) > 1e-3) {
                lineTo(firstX, firstY)
            }
        }

        if (!reverseCubics) {
            var base = 0
            repeat(count) {
                emitCubic(
                    c1x = cubicBuffer[base + 2],
                    c1y = cubicBuffer[base + 3],
                    c2x = cubicBuffer[base + 4],
                    c2y = cubicBuffer[base + 5],
                    p3x = cubicBuffer[base + 6],
                    p3y = cubicBuffer[base + 7],
                    octant = octant,
                    flip = flip,
                    scaleX = scaleX,
                    scaleY = scaleY,
                    quadrantOffset = quadrantOffset,
                )
                base += CUBIC_STRIDE
            }
        } else {
            var base = (count - 1) * CUBIC_STRIDE
            repeat(count) {
                emitCubic(
                    c1x = cubicBuffer[base + 4],
                    c1y = cubicBuffer[base + 5],
                    c2x = cubicBuffer[base + 2],
                    c2y = cubicBuffer[base + 3],
                    p3x = cubicBuffer[base],
                    p3y = cubicBuffer[base + 1],
                    octant = octant,
                    flip = flip,
                    scaleX = scaleX,
                    scaleY = scaleY,
                    quadrantOffset = quadrantOffset,
                )
                base -= CUBIC_STRIDE
            }
        }
    }

    private fun emitCubic(
        c1x: Double,
        c1y: Double,
        c2x: Double,
        c2y: Double,
        p3x: Double,
        p3y: Double,
        octant: Octant,
        flip: Boolean,
        scaleX: Double,
        scaleY: Double,
        quadrantOffset: V,
    ) {
        var x1 = c1x
        var y1 = c1y
        if (flip) {
            val tmp = x1
            x1 = y1
            y1 = tmp
        }
        x1 = (x1 + octant.offset.x) * scaleX + quadrantOffset.x
        y1 = (y1 + octant.offset.y) * scaleY + quadrantOffset.y

        var x2 = c2x
        var y2 = c2y
        if (flip) {
            val tmp = x2
            x2 = y2
            y2 = tmp
        }
        x2 = (x2 + octant.offset.x) * scaleX + quadrantOffset.x
        y2 = (y2 + octant.offset.y) * scaleY + quadrantOffset.y

        var x3 = p3x
        var y3 = p3y
        if (flip) {
            val tmp = x3
            x3 = y3
            y3 = tmp
        }
        x3 = (x3 + octant.offset.x) * scaleX + quadrantOffset.x
        y3 = (y3 + octant.offset.y) * scaleY + quadrantOffset.y

        sink.cubicTo(
            x1.toFloat(), y1.toFloat(),
            x2.toFloat(), y2.toFloat(),
            x3.toFloat(), y3.toFloat(),
        )
        lastX = x3
        lastY = y3
    }

    private fun addRectangularQuadrant(
        quadrant: Quadrant,
        reverse: Boolean,
        scaleX: Double,
        scaleY: Double,
    ) {
        val top = quadrant.top
        val right = quadrant.right
        fun tf(point: V) = V(
            point.x * scaleX + quadrant.offset.x,
            point.y * scaleY + quadrant.offset.y,
        )
        lineTo(tf(top.offset + V(top.seA, top.seA)))
        if (!reverse) {
            lineTo(tf(right.offset + V(right.seA, 0.0)))
        } else {
            lineTo(tf(top.offset + V(0.0, top.seA)))
        }
    }
}
