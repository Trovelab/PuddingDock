package com.trovelab.puddingdock.ui.navigation

import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.withFrameNanos
import com.trovelab.puddingdock.core.SpringDescription
import com.trovelab.puddingdock.core.SpringSimulation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

/**
 * Counterpart of `_Spring`: a spring whose target can be retargeted by a
 * finger on every frame. Like Flutter, it stops at the `isDone` tolerance and
 * lands exactly on the target.
 *
 * Reading [value] in the Compose draw phase only invalidates drawing, not
 * composition.
 */
internal class SpringValue(
    initial: Double,
    private val scope: CoroutineScope,
    private val rest: Double = 1e-3,
) {
    private val state = mutableDoubleStateOf(initial)
    private val listeners = mutableListOf<() -> Unit>()

    private var simulation: SpringSimulation? = null
    private var spring: SpringDescription? = null
    private var targetValue: Double = initial
    private var startNanos: Long = 0L
    private var lastNanos: Long = 0L
    private var started: Boolean = false
    private var job: Job? = null

    val value: Double
        get() = state.doubleValue

    val target: Double
        get() = if (simulation == null) value else targetValue

    val velocity: Double
        get() {
            val simulation = simulation
            if (simulation == null || !started) {
                return 0.0
            }
            return simulation.dx((lastNanos - startNanos) / 1_000_000_000.0)
        }

    val acceleration: Double
        get() {
            val simulation = simulation ?: return 0.0
            val spring = spring ?: return 0.0
            return (
                spring.stiffness * (targetValue - value) -
                    spring.damping * velocity
                ) / spring.mass
        }

    fun addListener(listener: () -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    fun springTo(target: Double, spring: SpringDescription) {
        val currentVelocity = velocity
        simulation = SpringSimulation(
            spring = spring,
            start = value,
            end = target,
            initialVelocity = currentVelocity,
            distanceTolerance = rest,
            velocityTolerance = rest * sqrt(spring.stiffness / spring.mass),
        )
        this.spring = spring
        targetValue = target

        if (job?.isActive == true) {
            if (started) {
                startNanos = lastNanos
            }
            return
        }
        startNanos = 0L
        started = false
        job = scope.launch {
            while (this@SpringValue.simulation != null) {
                withFrameNanos { now ->
                    val sim = this@SpringValue.simulation
                    if (sim == null) {
                        return@withFrameNanos
                    }
                    val time: Double
                    if (!started) {
                        startNanos = now
                        started = true
                        time = 0.0
                    } else {
                        time = (now - startNanos) / 1_000_000_000.0
                    }
                    lastNanos = now
                    if (sim.isDone(time)) {
                        state.doubleValue = targetValue
                        this@SpringValue.simulation = null
                        this@SpringValue.spring = null
                    } else {
                        state.doubleValue = sim.x(time)
                    }
                    notifyListeners()
                }
            }
            job = null
        }
    }

    fun jumpTo(value: Double) {
        job?.cancel()
        job = null
        simulation = null
        spring = null
        state.doubleValue = value
        notifyListeners()
    }

    fun dispose() {
        job?.cancel()
        job = null
        simulation = null
        spring = null
        listeners.clear()
    }

    private fun notifyListeners() {
        if (listeners.isEmpty()) {
            return
        }
        val snapshot = listeners.toList()
        for (listener in snapshot) {
            listener()
        }
    }
}
