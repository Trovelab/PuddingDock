package com.trovelab.puddingdock.demo

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Material Symbols `app_badging` icon (Apache-2.0). Compose's
 * `material-icons-extended` stops at 1.7.8 and only contains Material Icons,
 * not this Material Symbols glyph, so the sample builds the [ImageVector]
 * directly from the original 24dp path.
 * The library does not care where icons come from; any [ImageVector] works.
 */
internal val AppBadgingIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "AppBadging",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f,
    )
        .addPath(
            pathData = addPathNodes(
                "M80,480Q80,392 114,317Q148,242 207,187Q266,132 343,103.5" +
                    "Q420,75 508,81Q525,83 535,95.5Q545,108 542,125Q539,142" +
                    " 525.5,152Q512,162 495,161Q426,158 365.5,180.5Q305,203" +
                    " 259,247Q213,291 186.5,350.5Q160,410 160,480Q160,614" +
                    " 253,707Q346,800 480,800Q549,800 608.5,773.5Q668,747" +
                    " 712,701Q758,653 780,592Q802,531 799,465Q798,448" +
                    " 808,434.5Q818,421 835,418Q852,415 864.5,425Q877,435" +
                    " 879,452Q885,539 856.5,616Q828,693 774,752Q717,814" +
                    " 641,847Q565,880 480,880Q397,880 324,848.5Q251,817" +
                    " 197,763Q143,709 111.5,636Q80,563 80,480ZM720,360" +
                    "Q670,360 635,325Q600,290 600,240Q600,190 635,155" +
                    "Q670,120 720,120Q770,120 805,155Q840,190 840,240" +
                    "Q840,290 805,325Q770,360 720,360Z",
            ),
            fill = SolidColor(Color.Black),
        )
        .build()
}
