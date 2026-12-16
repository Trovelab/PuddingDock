package com.trovelab.puddingdock.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt


class SpringDescription(
    val mass: Double,
    val stiffness: Double,
    val damping: Double,
) {
    companion object {
        fun withDampingRatio(
            mass: Double = 1.0,
            stiffness: Double,
            ratio: Double = 1.0,
        ) = SpringDescription(
            mass = mass,
            stiffness = stiffness,
            damping = ratio * 2.0 * sqrt(mass * stiffness),
        )

        fun withDurationAndBounce(
            durationMillis: Int,
            bounce: Double = 0.0,
        ): SpringDescription {
            val durationSeconds = durationMillis / 1000.0
            val mass = 1.0
            val stiffness = 4.0 * Math.PI * Math.PI * mass / durationSeconds.pow(2)
            val dampingRatio = if (bounce > 0) 1.0 - bounce else 1.0 / (bounce + 1.0)
            return SpringDescription(
                mass = mass,
                stiffness = stiffness,
                damping = dampingRatio * 2.0 * sqrt(mass * stiffness),
            )
        }
    }
}

/**
 * Analytic solution of Flutter's `SpringSimulation`. Like Flutter, `isDone`
 * checks both displacement and velocity against the tolerances, so the
 * settling time is identical.
 */
class SpringSimulation(
    spring: SpringDescription,
    start: Double,
    private val end: Double,
    initialVelocity: Double,
    private val distanceTolerance: Double,
    private val velocityTolerance: Double,
) {
    private val solution: SpringSolution

    init {
        val discriminant =
            spring.damping * spring.damping - 4.0 * spring.mass * spring.stiffness
        solution = when {
            discriminant > 0.0 -> OverdampedSolution(
                spring, start - end, initialVelocity,
            )
            discriminant < 0.0 -> UnderdampedSolution(
                spring, start - end, initialVelocity,
            )
            else -> CriticalSolution(spring, start - end, initialVelocity)
        }
    }

    fun x(time: Double): Double = end + solution.x(time)

    fun dx(time: Double): Double = solution.dx(time)

    fun isDone(time: Double): Boolean =
        abs(solution.x(time)) <= distanceTolerance &&
            abs(solution.dx(time)) <= velocityTolerance
}

private abstract class SpringSolution {
    abstract fun x(time: Double): Double
    abstract fun dx(time: Double): Double
}

private class CriticalSolution(
    spring: SpringDescription,
    distance: Double,
    velocity: Double,
) : SpringSolution() {
    private val r = -spring.damping / (2.0 * spring.mass)
    private val c1 = distance
    private val c2 = velocity - r * distance

    override fun x(time: Double): Double = (c1 + c2 * time) * exp(r * time)

    override fun dx(time: Double): Double {
        val power = exp(r * time)
        return r * (c1 + c2 * time) * power + c2 * power
    }
}

private class OverdampedSolution(
    spring: SpringDescription,
    distance: Double,
    velocity: Double,
) : SpringSolution() {
    private val r1: Double
    private val r2: Double
    private val c1: Double
    private val c2: Double

    init {
        val cmk =
            spring.damping * spring.damping - 4.0 * spring.mass * spring.stiffness
        r1 = (-spring.damping - sqrt(cmk)) / (2.0 * spring.mass)
        r2 = (-spring.damping + sqrt(cmk)) / (2.0 * spring.mass)
        c2 = (velocity - r1 * distance) / (r2 - r1)
        c1 = distance - c2
    }

    override fun x(time: Double): Double = c1 * exp(r1 * time) + c2 * exp(r2 * time)

    override fun dx(time: Double): Double =
        c1 * r1 * exp(r1 * time) + c2 * r2 * exp(r2 * time)
}

private class UnderdampedSolution(
    spring: SpringDescription,
    distance: Double,
    velocity: Double,
) : SpringSolution() {
    private val w: Double
    private val r: Double
    private val c1: Double
    private val c2: Double

    init {
        w = sqrt(
            4.0 * spring.mass * spring.stiffness -
                spring.damping * spring.damping,
        ) / (2.0 * spring.mass)
        r = -(spring.damping / 2.0 / spring.mass)
        c1 = distance
        c2 = (velocity - r * distance) / w
    }

    override fun x(time: Double): Double =
        exp(r * time) * (c1 * cos(w * time) + c2 * sin(w * time))

    override fun dx(time: Double): Double {
        val power = exp(r * time)
        val cosine = cos(w * time)
        val sine = sin(w * time)
        return power * (c2 * w * cosine - c1 * w * sine) +
            r * power * (c2 * sine + c1 * cosine)
    }
}

/**
 * Implements Flutter's `VelocityTracker` exactly: 20 samples, a 100 ms window,
 * and a quadratic least-squares fit. The dock's fling feel depends on these
 * parameters, so Android's built-in VelocityTracker is not a substitute.
 */
class FlutterVelocityTracker {
    private class Sample(val timeUs: Long, val x: Float, val y: Float)

    private val samples = arrayOfNulls<Sample>(HISTORY_SIZE)
    private var index = 0
    private var lastAddRealtimeNanos = 0L
    private var hasSample = false

    fun addPosition(timeUs: Long, x: Float, y: Float) {
        lastAddRealtimeNanos = System.nanoTime()
        hasSample = true
        index += 1
        if (index == HISTORY_SIZE) {
            index = 0
        }
        samples[index] = Sample(timeUs, x, y)
    }

    fun velocityX(): Float {
        return velocityEstimate() ?: 0f
    }

    private fun velocityEstimate(): Float? {
        if (!hasSample ||
            (System.nanoTime() - lastAddRealtimeNanos) / 1_000_000.0 >
            ASSUME_POINTER_MOVE_STOPPED_MS
        ) {
            return 0f
        }
        val newest = samples[index] ?: return null
        var cursor = index
        var previous = newest
        var oldest = newest
        val time = ArrayList<Double>(HISTORY_SIZE)
        val positions = ArrayList<Double>(HISTORY_SIZE)
        val weights = ArrayList<Double>(HISTORY_SIZE)
        var sampleCount = 0

        do {
            val sample = samples[cursor] ?: break
            val age = (newest.timeUs - sample.timeUs) / 1000.0
            val delta = abs(sample.timeUs - previous.timeUs) / 1000.0
            previous = sample
            if (age > HORIZON_MS || delta > ASSUME_POINTER_MOVE_STOPPED_MS) {
                break
            }
            oldest = sample
            positions.add(sample.x.toDouble())
            weights.add(1.0)
            time.add(-age)
            cursor = if (cursor == 0) HISTORY_SIZE.let { it } - 1 else cursor - 1
            sampleCount += 1
        } while (sampleCount < HISTORY_SIZE)

        if (sampleCount < MIN_SAMPLE_SIZE) {
            return 0f
        }
        val fit = leastSquaresDegree2(time, positions, weights) ?: return 0f
        // Convert from per millisecond to per second.
        return (fit[1] * 1000.0).toFloat()
    }

    private fun leastSquaresDegree2(
        time: List<Double>,
        values: List<Double>,
        weights: List<Double>,
    ): DoubleArray? {
        // Normal equations AᵀWA·c = AᵀWv, with columns of A equal to [1, t, t²].
        var s0 = 0.0
        var s1 = 0.0
        var s2 = 0.0
        var s3 = 0.0
        var s4 = 0.0
        var b0 = 0.0
        var b1 = 0.0
        var b2 = 0.0
        for (i in time.indices) {
            val t = time[i]
            val value = values[i]
            val w = weights[i]
            val t2 = t * t
            s0 += w
            s1 += w * t
            s2 += w * t2
            s3 += w * t2 * t
            s4 += w * t2 * t2
            b0 += w * value
            b1 += w * t * value
            b2 += w * t2 * value
        }
        val matrix = arrayOf(
            doubleArrayOf(s0, s1, s2, b0),
            doubleArrayOf(s1, s2, s3, b1),
            doubleArrayOf(s2, s3, s4, b2),
        )
        // 3x3 Gaussian elimination with partial pivoting.
        for (column in 0 until 3) {
            var pivot = column
            for (row in column + 1 until 3) {
                if (abs(matrix[row][column]) > abs(matrix[pivot][column])) {
                    pivot = row
                }
            }
            if (abs(matrix[pivot][column]) < 1e-12) {
                return null
            }
            if (pivot != column) {
                val swap = matrix[pivot]
                matrix[pivot] = matrix[column]
                matrix[column] = swap
            }
            val divisor = matrix[column][column]
            for (i in column..3) {
                matrix[column][i] /= divisor
            }
            for (row in 0 until 3) {
                if (row == column) {
                    continue
                }
                val factor = matrix[row][column]
                if (factor == 0.0) {
                    continue
                }
                for (i in column..3) {
                    matrix[row][i] -= factor * matrix[column][i]
                }
            }
        }
        return doubleArrayOf(matrix[0][3], matrix[1][3], matrix[2][3])
    }

    private companion object {
        const val ASSUME_POINTER_MOVE_STOPPED_MS = 40.0
        const val HISTORY_SIZE = 20
        const val HORIZON_MS = 100.0
        const val MIN_SAMPLE_SIZE = 3
    }
}

/** Flutter's `_rubberBand`. */
fun rubberBand(overshoot: Double, limit: Double): Double {
    if (limit <= 0.0) {
        return 0.0
    }
    val pull = 1.0 - 1.0 / (abs(overshoot) * 0.55 / limit + 1.0)
    return limit * pull * sign(overshoot)
}

/** Flutter's `saturate`, i.e. tanh. */
fun saturate(value: Double): Double = 1.0 - 2.0 / (exp(2.0 * value) + 1.0)

fun springToleranceVelocity(spring: SpringDescription, rest: Double): Double =
    rest * sqrt(spring.stiffness / spring.mass)

fun maxTolerance(a: Double, b: Double): Double = max(a, b)
