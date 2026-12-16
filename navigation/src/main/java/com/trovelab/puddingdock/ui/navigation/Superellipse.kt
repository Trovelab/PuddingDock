package com.trovelab.puddingdock.ui.navigation

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import com.trovelab.puddingdock.core.SuperellipsePathSink
import com.trovelab.puddingdock.core.rSuperellipsePath

internal class ComposeSuperellipseSink : SuperellipsePathSink {
    private lateinit var path: Path

    fun buildPath(bounds: Rect, radius: Float, path: Path): Path {
        this.path = path
        rSuperellipsePath(
            left = bounds.left,
            top = bounds.top,
            right = bounds.right,
            bottom = bounds.bottom,
            radius = radius,
            sink = this,
        )
        return path
    }

    override fun reset() {
        path.reset()
    }

    override fun moveTo(x: Float, y: Float) {
        path.moveTo(x, y)
    }

    override fun lineTo(x: Float, y: Float) {
        path.lineTo(x, y)
    }

    override fun cubicTo(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        x3: Float,
        y3: Float,
    ) {
        path.cubicTo(x1, y1, x2, y2, x3, y3)
    }

    override fun close() {
        path.close()
    }
}
