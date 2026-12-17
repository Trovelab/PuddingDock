@file:OptIn(
    androidx.compose.ui.text.ExperimentalTextApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class,
)

package com.trovelab.puddingdock.ui.navigation

import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.areAnyPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trovelab.puddingdock.core.DockLayout
import com.trovelab.puddingdock.core.FlutterVelocityTracker
import com.trovelab.puddingdock.core.SpringDescription
import com.trovelab.puddingdock.core.rubberBand
import com.trovelab.puddingdock.core.saturate
import kotlinx.coroutines.CoroutineScope
import kotlin.jvm.JvmName
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * A destination in the dock. The caller supplies any Compose [ImageVector],
 * including Material Icons; the library ships no icons, labels, or fixed
 * destination count.
 *
 * Use [NavigationDockPainterDestination] for bitmaps such as PNG or WebP.
 */
@Immutable
class NavigationDockDestination(
    val icon: ImageVector,
    val label: String,
    /** Badge in the top-right corner of the icon; `null` hides it. */
    val badge: DockBadge? = null,
)

/**
 * A destination that uses any Compose [Painter] as its icon, such as a PNG or
 * WebP loaded with `painterResource`.
 *
 * [selectedPainter] is optional: while the dock lens is on this destination,
 * it replaces [painter]. When [tinted] is `true` the icon is tinted with the
 * dock colors; set it to `false` to keep the image's own colors, which suits
 * colorful PNG/WebP assets.
 */
@Immutable
class NavigationDockPainterDestination(
    val painter: Painter,
    val label: String,
    /** Badge in the top-right corner of the icon; `null` hides it. */
    val badge: DockBadge? = null,
    /** Icon used for the selected state; `null` falls back to [painter]. */
    val selectedPainter: Painter? = null,
    /** Whether to tint the icon with the dock colors; `false` uses the image's own colors. */
    val tinted: Boolean = true,
)

@Immutable
private data class DockDestinationContent(
    val painter: Painter,
    val label: String,
    val badge: DockBadge?,
    val selectedPainter: Painter? = null,
    val tinted: Boolean = true,
)

/**
 * A badge on a dock icon. When [count] is `null` only a dot is drawn;
 * otherwise a numeric pill is drawn. Colors can be set per badge.
 */
@Immutable
data class DockBadge(
    /** Badge count; `null` draws a plain dot. Values above 99 render as `99+`. */
    val count: Int? = null,
    /** Badge background color. */
    val color: Color = DefaultColor,
) {
    companion object {
        val DefaultColor = Color(0xFFE53935)
    }
}

/**
 * Adjustable dock parameters. The defaults are tuned for the stock look and
 * match the native API, so rendering with no [DockStyle] uses the standard
 * appearance.
 */
@Immutable
data class DockStyle(
    /** Opacity of the bar and lens surfaces, 0.3–1. */
    val opacity: Float = 1f,
    /** Bar height (62dp plus font-scale compensation). */
    val barHeight: Dp = 62.dp,
    /** Horizontal margin from the screen edges. */
    val edgeMargin: Dp = 21.dp,
    /** Superellipse corner radius; at half the shortest side it becomes a full capsule. */
    val cornerRadius: Dp = 1000.dp,
    /** Icon side length. */
    val iconSize: Dp = 28.dp,
    /** Accent color of the selected icon; `null` uses MaterialTheme's primary. */
    val accentColor: Color? = null,
    /** Whether to draw dock labels. */
    val showLabels: Boolean = true,
    /** Whether to draw dock icons. */
    val showIcons: Boolean = true,
    /** Scale applied to the selected item inside the lens. */
    val lensMagnify: Float = 0.16f,
    /** Base growth of the whole bar while pressed. */
    val pressGrowth: Dp = 16.dp,
    /** Strength multiplier of the lens jelly deformation. */
    val jellyStrength: Float = 1f,
    /** Projection duration on fling release; determines how many extra cells it can travel. */
    val flingProjectionMs: Int = 100,
    /** Entry (rise) animation duration. */
    val entryDurationMs: Int = 300,
    /** Exit (sink) animation duration. */
    val exitDurationMs: Int = 300,
    /** Whether to trigger a light haptic tick when the selection changes. */
    val haptics: Boolean = true,
    /** Whether the lens snaps and highlights on pointer hover. */
    val hoverHighlight: Boolean = true,
    /** Label font size in sp. Defaults to 10.sp. */
    val labelSize: TextUnit = 10.sp,
    /** Unselected label color; `null` uses MaterialTheme's onSurfaceVariant. */
    val labelColor: Color? = null,
    /** Selected label color; `null` uses the accent color (accentColor or primary). */
    val selectedLabelColor: Color? = null,
    /**
     * Tint of unselected icons; `null` uses MaterialTheme's onSurfaceVariant.
     * Only applies to icons with `tinted = true`.
     */
    val iconColor: Color? = null,
    /** Background color of the bar; `null` uses the theme surface color. */
    val barColor: Color? = null,
    /** Background color of the selection lens; `null` uses the theme surface color. */
    val lensColor: Color? = null,
    /** Bar stroke width; `0.dp` disables the stroke. Drawn centered on the bar edge. */
    val barStrokeWidth: Dp = 0.dp,
    /** Bar stroke color; `null` uses a subtle theme outline color. */
    val barStrokeColor: Color? = null,
    /** Opacity multiplier, 0–1, applied on top of the bar stroke color's alpha. */
    val barStrokeAlpha: Float = 1f,
    /** Blur radius of the bar drop shadow; `0.dp` disables the shadow. */
    val barShadowRadius: Dp = 24.dp,
    /** Horizontal offset of the bar drop shadow. */
    val barShadowOffsetX: Dp = 0.dp,
    /** Vertical offset of the bar drop shadow. */
    val barShadowOffsetY: Dp = 8.dp,
    /** Bar drop shadow color; `null` uses black. */
    val barShadowColor: Color? = null,
    /** Opacity multiplier, 0–1, of the bar drop shadow; `0f` disables it. */
    val barShadowAlpha: Float = 1f,
)

/** Vertical space page content should reserve below the dock. */
@Composable
fun navigationDockInset(style: DockStyle = DockStyle()): Dp {
    val density = LocalDensity.current
    val bottomInset = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
    // Match navigationDockInset: compensate only for font scaling.
    val scaledLabel = with(density) { style.labelSize.toDp() }
    return style.barHeight + (scaledLabel - style.labelSize.value.dp) +
        maxOf(style.edgeMargin, bottomInset)
}

/**
 * Android floating navigation bar implemented in Jetpack Compose.
 *
 * This is not a regular NavigationBar: it is an iOS 27-style floating island
 * where the selected destination is represented by a stretchable lens. While
 * pressed, the whole bar swells, the lens lifts and follows the finger, and on
 * release it travels extra cells based on fling velocity. All motion comes
 * from the same analytic springs as Flutter; Compose's AnimationController is
 * not used.
 *
 * [onSelected] fires only when the selection changes; [onReselected] fires when
 * the current destination is tapped again and can be used to scroll back to
 * the top. A drag release never triggers [onReselected]. Each destination is
 * exposed to accessibility services as its own [Role.Tab]: its label is the
 * content description, with selected state and a click action.
 */
@Composable
fun NavigationDock(
    destinations: List<NavigationDockDestination>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    onReselected: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    style: DockStyle = DockStyle(),
) {
    val contents = destinations.map { destination ->
        DockDestinationContent(
            painter = rememberVectorPainter(destination.icon),
            label = destination.label,
            badge = destination.badge,
        )
    }
    NavigationDockContent(
        destinations = contents,
        selectedIndex = selectedIndex,
        onSelected = onSelected,
        onReselected = onReselected,
        modifier = modifier,
        visible = visible,
        style = style,
    )
}

/**
 * [NavigationDock] overload for painter-backed icons, such as PNG or WebP
 * resources loaded with `painterResource`.
 */
@Composable
@JvmName("NavigationDockWithPainters")
fun NavigationDock(
    destinations: List<NavigationDockPainterDestination>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    onReselected: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    style: DockStyle = DockStyle(),
) {
    NavigationDockContent(
        destinations = destinations.map { destination ->
            DockDestinationContent(
                painter = destination.painter,
                label = destination.label,
                badge = destination.badge,
                selectedPainter = destination.selectedPainter,
                tinted = destination.tinted,
            )
        },
        selectedIndex = selectedIndex,
        onSelected = onSelected,
        onReselected = onReselected,
        modifier = modifier,
        visible = visible,
        style = style,
    )
}

@Composable
private fun NavigationDockContent(
    destinations: List<DockDestinationContent>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    onReselected: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    style: DockStyle = DockStyle(),
) {
    val density = LocalDensity.current
    val colorScheme = MaterialTheme.colorScheme
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer(cacheSize = 16)

    val slopPx = with(density) { 8.dp.toPx() }
    val touchSlopPx = with(density) { 18.dp.toPx() }
    val topRoomPx = with(density) { 8.dp.toPx() }
    val barPaddingPx = with(density) { 4.dp.toPx() }
    val labelInsetPx = with(density) { 2.dp.toPx() }
    val labelGapPx = with(density) { 1.dp.toPx() }
    val contentLiftPx = with(density) { 1.dp.toPx() }
    val iconSizePx = with(density) { style.iconSize.toPx() }
    val edgeMarginPx = with(density) { style.edgeMargin.toPx() }
    val bottomInsetPx = with(density) {
        WindowInsets.systemBars.asPaddingValues().calculateBottomPadding().toPx()
    }
    val bottomMarginPx = max(edgeMarginPx, bottomInsetPx)
    // Match navigationDockInset: compensate only for font scaling.
    val scaledLabelPx = with(density) { style.labelSize.toPx() }
    val labelBasePx = with(density) { style.labelSize.value.dp.toPx() }
    val barHeightPx = with(density) { style.barHeight.toPx() } +
        (scaledLabelPx - labelBasePx)
    val rootHeightPx = topRoomPx + barHeightPx + bottomMarginPx
    val dockHeight = with(density) { rootHeightPx.toDp() }

    val labelLineHeight = style.labelSize * 1.2f
    val labelStyle = TextStyle(
        fontSize = style.labelSize,
        lineHeight = labelLineHeight,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp,
        color = style.labelColor ?: colorScheme.onSurfaceVariant,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None,
        ),
    )

    val labels = remember(destinations) { destinations.map { it.label } }
    // ImageVectors and arbitrary Painters (including PNGs) are drawn directly
    // through VectorPainter/BitmapPainter, so the library never needs to know
    // where an icon came from.
    val iconPainters = destinations.map { it.painter }
    val measuredLabels = remember(labels, labelStyle, textMeasurer, density) {
        labels.map { label ->
            textMeasurer.measure(
                text = AnnotatedString(label),
                style = labelStyle,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
        }
    }
    val labelHeightPx = with(density) { labelLineHeight.toPx() }

    val dark = colorScheme.surface.luminance() < 0.5f
    val colors = DockColors(
        bar = style.barColor
            ?: if (dark) colorScheme.surfaceContainerHigh else colorScheme.surfaceBright,
        lens = style.lensColor
            ?: if (dark) colorScheme.surfaceContainerHighest else colorScheme.surfaceContainer,
        onSurface = colorScheme.onSurface,
        icon = style.iconColor ?: colorScheme.onSurfaceVariant,
        primary = style.accentColor ?: colorScheme.primary,
        shadow = style.barShadowColor ?: Color.Black,
        dark = dark,
        barStroke = style.barStrokeColor
            ?: colorScheme.outline.copy(alpha = if (dark) 0.32f else 0.24f),
    )
    val selectedLabelColor = style.selectedLabelColor ?: colors.primary

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(dockHeight),
    ) {
        val rootWidthPx = constraints.maxWidth.toFloat()
        val destinationCount = destinations.size
        val availableBarWidth = max(rootWidthPx - edgeMarginPx * 2f, 0f)
        val widthCap = if (destinationCount >= DockLayout.FULL_WIDTH_COUNT) {
            with(density) { 440.dp.toPx() } - edgeMarginPx * 2f
        } else {
            destinationCount * with(density) { 86.dp.toPx() } + barPaddingPx * 4f
        }
        val barWidthPx = min(availableBarWidth, widthCap)
        val barLeftPx = (rootWidthPx - barWidthPx) / 2f
        val barRect = Rect(
            left = barLeftPx,
            top = topRoomPx,
            right = barLeftPx + barWidthPx,
            bottom = topRoomPx + barHeightPx,
        )
        val contentWidthPx = max(barWidthPx - barPaddingPx * 2f, 0f)
        val contentHeightPx = max(barHeightPx - barPaddingPx * 2f, 0f)
        val layout = remember(contentWidthPx, measuredLabels, style.showLabels) {
            DockLayout.compute(
                span = contentWidthPx.toDouble(),
                titles = if (style.showLabels) {
                    measuredLabels.map { it.size.width.toDouble() }
                } else {
                    List(destinations.size) { 0.0 }
                },
                unit = density.density.toDouble(),
            )
        }

        var labelScale = 1f
        if (style.showLabels) {
            for (index in layout.cells.indices) {
                val room = layout.cells[index].toFloat() - labelInsetPx * 2f
                val width = measuredLabels[index].size.width.toFloat()
                if (width > room && width > 0f) {
                    labelScale = min(labelScale, room / width)
                }
            }
        }
        labelScale = max(labelScale, 0.9f)

        val (labelLayouts, selectedLabelLayouts) = remember(
            labels,
            labelScale,
            layout,
            labelStyle,
            textMeasurer,
            labelInsetPx,
            selectedLabelColor,
        ) {
            fun measure(color: Color): List<TextLayoutResult> =
                labels.mapIndexed { index, label ->
                    val room = (layout.cells[index] - labelInsetPx * 2f)
                        .coerceAtLeast(0.0)
                        .toInt()
                    textMeasurer.measure(
                        text = AnnotatedString(label),
                        style = labelStyle.copy(
                            fontSize = style.labelSize * labelScale,
                            lineHeight = labelLineHeight * labelScale,
                            color = color,
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        constraints = Constraints(maxWidth = room),
                    )
                }
            measure(labelStyle.color) to measure(selectedLabelColor)
        }

        val geometry = remember(
            rootWidthPx,
            rootHeightPx,
            barRect,
            contentWidthPx,
            contentHeightPx,
            layout,
            labelLayouts,
            selectedLabelLayouts,
            labelHeightPx,
            destinations,
            iconPainters,
            density,
            style,
        ) {
            DockGeometry(
                rootWidth = rootWidthPx,
                rootHeight = rootHeightPx,
                barRect = barRect,
                contentLeft = barRect.left + barPaddingPx,
                contentTop = barRect.top + barPaddingPx,
                contentHeight = contentHeightPx,
                contentInset = barPaddingPx,
                layout = layout,
                destinations = destinations,
                iconPainters = iconPainters,
                labelLayouts = labelLayouts,
                selectedLabelLayouts = selectedLabelLayouts,
                labelHeight = labelHeightPx,
                labelGap = labelGapPx,
                labelInset = labelInsetPx,
                contentLift = contentLiftPx,
                iconSize = iconSizePx,
                density = density.density,
                touchSlop = touchSlopPx,
                slop = slopPx,
                style = style,
            )
        }

        val controller = remember {
            DockController(
                scope = scope,
                initialSelected = selectedIndex,
                haptic = {},
            )
        }
        controller.haptic = {
            if (style.haptics) {
                view.performHapticFeedback(
                    android.view.HapticFeedbackConstants.CLOCK_TICK,
                )
            }
        }
        val clampedSelected = selectedIndex.coerceIn(
            0,
            max(destinations.size - 1, 0),
        )

        controller.geometry = geometry
        controller.selectedIndex = clampedSelected
        controller.onSelected = onSelected
        controller.onReselected = onReselected
        SideEffect { controller.onComposition() }

        val visibility = remember {
            Animatable(if (visible) 1f else 0f)
        }
        LaunchedEffect(visible, style.entryDurationMs, style.exitDurationMs) {
            if (!visible) {
                controller.cancelGesture()
                controller.exitHover()
            }
            val target = if (visible) 1f else 0f
            if (visibility.value == target) {
                return@LaunchedEffect
            }
            val easing = if (visible) {
                CubicBezierEasing(0f, 0f, 0f, 1f)
            } else {
                // FlippedCurve(Cubic(0.3, 0, 1, 1))。
                CubicBezierEasing(0f, 0f, 0.7f, 1f)
            }
            visibility.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = if (visible) {
                        style.entryDurationMs
                    } else {
                        style.exitDurationMs
                    },
                    easing = easing,
                ),
            )
        }

        Canvas(Modifier.fillMaxSize()) {
            controller.draw(
                scope = this,
                progress = visibility.value,
                colors = colors,
            )
        }

        val hitRect = Rect(
            left = barRect.left - slopPx,
            top = barRect.top - slopPx,
            right = barRect.right + slopPx,
            bottom = barRect.bottom + slopPx,
        )
        val hitWidth = with(density) { hitRect.width.toDp() }
        val hitHeight = with(density) { hitRect.height.toDp() }
        val hitOffsetX = hitRect.left.roundToInt()
        val hitOffsetY = hitRect.top.roundToInt()

        if (visible) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(hitOffsetX, hitOffsetY) }
                    .size(hitWidth, hitHeight)
                    .pointerInput(Unit) {
                        var activeId: PointerId? = null
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                when (event.type) {
                                    PointerEventType.Press -> {
                                        if (activeId == null) {
                                            val change = event.changes.firstOrNull {
                                                it.pressed && !it.previousPressed
                                            } ?: event.changes.firstOrNull()
                                            if (change != null) {
                                                val primary = change.type != PointerType.Mouse ||
                                                    event.buttons.isPrimaryPressed
                                                if (primary) {
                                                    activeId = change.id
                                                    change.consume()
                                                    val barLocal = Offset(
                                                        change.position.x - slopPx,
                                                        change.position.y - slopPx,
                                                    )
                                                    controller.onDown(
                                                        barLocal = barLocal,
                                                        timeUs = change.uptimeMillis * 1000L,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    PointerEventType.Move -> {
                                        val id = activeId
                                        if (id != null) {
                                            val change = event.changes.firstOrNull { it.id == id }
                                            if (change != null) {
                                                change.consume()
                                                controller.onMove(
                                                    barLocal = Offset(
                                                        change.position.x - slopPx,
                                                        change.position.y - slopPx,
                                                    ),
                                                    timeUs = change.uptimeMillis * 1000L,
                                                )
                                            }
                                        } else {
                                            val change = event.changes.firstOrNull()
                                            if (change != null &&
                                                change.type == PointerType.Mouse &&
                                                !event.buttons.areAnyPressed
                                            ) {
                                                val local = Offset(
                                                    change.position.x - slopPx,
                                                    change.position.y - slopPx,
                                                )
                                                // MouseRegion covers only the
                                                // bar itself; the 8dp hit-area
                                                // extension does not count as
                                                // hover.
                                                val inBar = local.x >= 0f &&
                                                    local.y >= 0f &&
                                                    local.x <= size.width - slopPx * 2f &&
                                                    local.y <= size.height - slopPx * 2f
                                                if (inBar) {
                                                    controller.onHover(local)
                                                } else {
                                                    controller.exitHover()
                                                }
                                            }
                                        }
                                    }

                                    PointerEventType.Release -> {
                                        val id = activeId
                                        if (id != null) {
                                            val change = event.changes.firstOrNull { it.id == id }
                                            if (change != null) {
                                                change.consume()
                                                activeId = null
                                                controller.onUp(
                                                    barLocal = Offset(
                                                        change.position.x - slopPx,
                                                        change.position.y - slopPx,
                                                    ),
                                                    timeUs = change.uptimeMillis * 1000L,
                                                    commit = true,
                                                )
                                            }
                                        }
                                    }

                                    PointerEventType.Exit -> {
                                        if (activeId == null) {
                                            controller.exitHover()
                                        }
                                    }

                                    else -> Unit
                                }
                            }
                        }
                    },
            )
            DockSemanticsOverlay(
                position = IntOffset(
                    x = (barRect.left + barPaddingPx).roundToInt(),
                    y = (barRect.top + barPaddingPx).roundToInt(),
                ),
                width = with(density) { contentWidthPx.toDp() },
                height = with(density) { contentHeightPx.toDp() },
                cellWidths = layout.cells,
                destinations = destinations,
                selectedIndex = clampedSelected,
                onSelected = onSelected,
                onReselected = onReselected,
            )
        }
    }
}

/**
 * Transparent semantics layer over the canvas-drawn dock. It exposes labels,
 * selected state, and click actions to TalkBack and UI tests without
 * registering pointer input, so it never intercepts the dock's custom
 * gestures.
 */
@Composable
private fun DockSemanticsOverlay(
    position: IntOffset,
    width: Dp,
    height: Dp,
    cellWidths: List<Double>,
    destinations: List<DockDestinationContent>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    onReselected: (Int) -> Unit,
) {
    val density = LocalDensity.current
    Box(
        modifier = Modifier
            .offset { position }
            .size(width, height),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .selectableGroup(),
        ) {
            cellWidths.forEachIndexed { index, cellWidthPx ->
                val destination = destinations[index]
                Box(
                    modifier = Modifier
                        .width(with(density) { cellWidthPx.toFloat().toDp() })
                        .fillMaxHeight()
                        .semantics {
                            contentDescription = destination.label
                            role = Role.Tab
                            selected = index == selectedIndex
                            onClick {
                                if (index == selectedIndex) {
                                    onReselected(index)
                                } else {
                                    onSelected(index)
                                }
                                true
                            }
                        },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Geometry and colors
// ---------------------------------------------------------------------------

private class DockGeometry(
    val rootWidth: Float,
    val rootHeight: Float,
    val barRect: Rect,
    val contentLeft: Float,
    val contentTop: Float,
    val contentHeight: Float,
    val contentInset: Float,
    val layout: DockLayout,
    val destinations: List<DockDestinationContent>,
    val iconPainters: List<Painter>,
    val labelLayouts: List<TextLayoutResult>,
    val selectedLabelLayouts: List<TextLayoutResult>,
    val labelHeight: Float,
    val labelGap: Float,
    val labelInset: Float,
    val contentLift: Float,
    val iconSize: Float,
    val density: Float,
    val touchSlop: Float,
    val slop: Float,
    val style: DockStyle,
)

private class DockColors(
    val bar: Color,
    val lens: Color,
    val onSurface: Color,
    val icon: Color,
    val primary: Color,
    val shadow: Color,
    val dark: Boolean,
    val barStroke: Color,
)

// ---------------------------------------------------------------------------
// Springs
// ---------------------------------------------------------------------------

private val trackSpring = SpringDescription.withDurationAndBounce(120)
private val pressSpring = SpringDescription.withDampingRatio(
    mass = 1.0,
    stiffness = 311.0,
    ratio = 0.593,
)
private val followSpring = SpringDescription.withDampingRatio(
    mass = 1.0,
    stiffness = 1024.0,
    ratio = 0.9,
)
private val liftSpring = SpringDescription.withDurationAndBounce(250)
private val liftReleaseSpring = SpringDescription.withDurationAndBounce(420, bounce = 0.12)
private val travelSpring = SpringDescription.withDurationAndBounce(400, bounce = 0.15)
private val jellySpring = SpringDescription.withDampingRatio(
    mass = 1.0,
    stiffness = 100.0,
    ratio = 0.4,
)
private val settleSpring = SpringDescription.withDurationAndBounce(500, bounce = 0.32)
private val hoverSpring = SpringDescription.withDurationAndBounce(260, bounce = 0.18)
private val fadeSpring = SpringDescription.withDurationAndBounce(200)

private const val OVERDRAG = 0.35
private const val LIFT_SNAP = 0.975
private const val LIFT_RELEASE = 0.04
private const val JELLY_REST = 3e-3
private const val HOVER_SWELL = 0.4
private const val HOVER_MAGNET = 0.2
private const val HOVER_PARALLAX = 0.5
private const val HOVER_ALPHA = 0.08

// ---------------------------------------------------------------------------
// State machine
// ---------------------------------------------------------------------------

private class DockController(
    private val scope: CoroutineScope,
    initialSelected: Int,
    haptic: () -> Unit,
) {
    var haptic: () -> Unit = haptic

    val lens = SpringValue(initialSelected.toDouble(), scope)
    val lift = SpringValue(0.0, scope)
    val hover = SpringValue(0.0, scope)
    val hoverShow = SpringValue(0.0, scope)
    val swell = SpringValue(0.0, scope)
    val stretch = SpringValue(0.0, scope)
    val jelly = SpringValue(0.0, scope, rest = JELLY_REST)
    private val parallax = mutableListOf<SpringValue>()
    private val badgeTextPaint = android.graphics.Paint(
        android.graphics.Paint.ANTI_ALIAS_FLAG,
    ).apply {
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val badgeFontMetrics = android.graphics.Paint.FontMetrics()
    private var normalTintColor: Color? = null
    private var selectedTintColor: Color? = null
    private var normalTintFilter: ColorFilter? = null
    private var selectedTintFilter: ColorFilter? = null

    // Reused across frames so drawing does not allocate Path/Paint objects.
    private val entrancePaint = Paint()
    private val barPaint = Paint()
    private val barStrokePaint = Paint().apply {
        style = PaintingStyle.Stroke
        strokeCap = StrokeCap.Round
        strokeJoin = StrokeJoin.Round
    }
    private val lensPaint = Paint()
    private val hoverPaint = Paint()
    private val shadowOuterPaint = android.graphics.Paint(
        android.graphics.Paint.ANTI_ALIAS_FLAG,
    ).apply {
        color = android.graphics.Color.TRANSPARENT
    }
    private val shadowInnerPaint = android.graphics.Paint(
        android.graphics.Paint.ANTI_ALIAS_FLAG,
    ).apply {
        color = android.graphics.Color.TRANSPARENT
    }
    private var shadowDark: Boolean? = null
    private var shadowDensity = Float.NaN
    private var shadowColor = Color.Unspecified
    private var shadowRadiusPx = Float.NaN
    private var shadowOffsetX = Float.NaN
    private var shadowOffsetY = Float.NaN
    private var shadowColorAlpha = Float.NaN
    private val barPath = Path()
    private var barPathRect = Rect.Zero
    private var barPathRadiusPx = Float.NaN
    private val reusableLensRect = DockLayout.LensRect(0.0, 0.0, 0.0, 0.0)
    private val lensPath = Path()
    private val hoverPath = Path()
    private val superellipseSink = ComposeSuperellipseSink()

    var geometry: DockGeometry = emptyGeometry()
    var selectedIndex: Int = initialSelected
    var onSelected: (Int) -> Unit = {}
    var onReselected: (Int) -> Unit = {}

    private var pointerActive = false
    private var pressedIndex: Int? = null
    private var pressX = 0.0
    private var dragging = false
    private var dropping = false
    private var tracker: FlutterVelocityTracker? = null
    private var cursor: Offset? = null
    private var hoverAt: Double? = null

    init {
        lens.addListener {
            wobble()
            dropLift()
        }
        lift.addListener {
            dropLift()
        }
    }

    private val lastIndex: Int get() = max(geometry.layout.cells.size - 1, 0)

    fun onComposition() {
        syncParallax(geometry.destinations.size)
        if (!geometry.style.hoverHighlight && (cursor != null || hoverAt != null)) {
            exitHover()
        }
        leanContent()
        if (!pointerActive && pressedIndex == null) {
            val rest = lensRest()
            if (abs(lens.target - rest) > 1e-9) {
                lens.springTo(rest, travelSpring)
            }
        }
    }

    private fun syncParallax(count: Int) {
        while (parallax.size > count) {
            parallax.removeAt(parallax.size - 1).dispose()
        }
        while (parallax.size < count) {
            parallax.add(SpringValue(0.0, scope))
        }
    }

    // -- Position mapping ----------------------------------------------------

    private fun spineMappedX(barLocal: Offset): Double {
        val width = geometry.barRect.width.toDouble()
        val height = geometry.barRect.height.toDouble()
        if (barLocal.x >= 0.0 && barLocal.x <= width &&
            barLocal.y >= 0.0 && barLocal.y <= height
        ) {
            return barLocal.x.toDouble()
        }
        val radius = min(width, height) / 2.0
        val low = min(radius, width / 2.0)
        val high = max(width - radius, width / 2.0)
        return barLocal.x.toDouble().coerceIn(low, high)
    }

    private fun positionAt(localX: Double): Double {
        val position = geometry.layout.positionOf(
            localX - DockLayout.BAR_PADDING * geometry.density,
        )
        val last = geometry.layout.cells.size - 1
        if (last < 0) {
            return 0.0
        }
        if (position < 0.0) {
            return rubberBand(position, OVERDRAG)
        }
        if (position > last) {
            return last + rubberBand(position - last, OVERDRAG)
        }
        return position
    }

    private fun indexAt(position: Double): Int {
        if (geometry.layout.cells.isEmpty()) {
            return 0
        }
        return geometry.layout.indexAt(geometry.layout.centerAt(position))
            .coerceIn(0, lastIndex)
    }

    private fun leanAt(position: Double): Double {
        val index = indexAt(position)
        return index + (position - index) * HOVER_MAGNET
    }

    private fun lensRest(): Double {
        val hovered = hoverAt
        if (hovered == null || indexAt(hovered) != selectedIndex) {
            return selectedIndex.toDouble()
        }
        return leanAt(hovered)
    }

    private fun leanLens() {
        if (pressedIndex != null) {
            return
        }
        if (geometry.layout.cells.isEmpty()) {
            return
        }
        if (indexAt(lens.target) != selectedIndex) {
            return
        }
        val rest = lensRest()
        if (lens.target != rest) {
            lens.springTo(rest, hoverSpring)
        }
    }

    private fun leanContent() {
        val hovered = hoverAt
        for (index in parallax.indices) {
            val offset = if (hovered == null) 0.0 else hovered - index
            val target = if (abs(offset) > 0.5) {
                0.0
            } else {
                offset * HOVER_MAGNET * HOVER_PARALLAX
            }
            val spring = parallax[index]
            if (target != spring.target) {
                spring.springTo(target, hoverSpring)
            }
        }
    }

    // -- Lens jelly ----------------------------------------------------------

    private fun wobble() {
        val velocity = lens.velocity
        val braking = max(0.0, -lens.acceleration * sign(velocity))
        val strength = geometry.style.jellyStrength.coerceAtLeast(0f).toDouble()
        val target = (0.2 * saturate(abs(velocity) / 3.0) -
            0.15 * saturate(braking / 25.0)) * strength
        if (target != jelly.target) {
            jelly.springTo(target, jellySpring)
        }
    }

    private fun dropLift() {
        if (!dropping || pointerActive || lift.value < LIFT_SNAP) {
            return
        }
        if (abs(lens.target - lens.value) > LIFT_RELEASE) {
            return
        }
        dropping = false
        // The lens retracts a little more slowly than it rises, so a long press
        // ends with a visible settle instead of reading as an instant shrink.
        lift.springTo(0.0, liftReleaseSpring)
    }

    // -- Gestures ------------------------------------------------------------

    fun onDown(barLocal: Offset, timeUs: Long) {
        pointerActive = true
        val mappedX = spineMappedX(barLocal)
        pressedIndex = null
        pressX = mappedX
        dragging = false
        dropping = false
        hoverShow.springTo(0.0, fadeSpring)
        hoverAt = null
        leanContent()
        swell.springTo(1.0, pressSpring)
        tracker = FlutterVelocityTracker().apply {
            addPosition(timeUs, mappedX.toFloat(), barLocal.y)
        }
        if (geometry.layout.cells.isEmpty()) {
            return
        }
        val position = positionAt(mappedX)
        val index = indexAt(position)
        pressedIndex = index
        lift.springTo(1.0, liftSpring)
        lens.springTo(index.toDouble(), travelSpring)
    }

    fun onMove(barLocal: Offset, timeUs: Long) {
        tracker?.addPosition(timeUs, barLocal.x, barLocal.y)
        slide(barLocal.x.toDouble())
    }

    private fun slide(localX: Double) {
        if (pressedIndex == null) {
            return
        }
        if (!dragging) {
            if (abs(localX - pressX) < geometry.touchSlop) {
                return
            }
            dragging = true
        }
        val width = geometry.barRect.width.toDouble()
        val height = geometry.barRect.height.toDouble()
        val overshoot = localX - localX.coerceIn(0.0, width)
        stretch.springTo(
            rubberBand(overshoot, min(width, height) * 7.0 / 32.0),
            trackSpring,
        )
        val position = positionAt(localX)
        lens.springTo(position, followSpring)
        val index = indexAt(position)
        if (index != pressedIndex) {
            haptic()
            pressedIndex = index
        }
    }

    private fun fling(velocityX: Double) {
        val pressed = pressedIndex
        if (!dragging || pressed == null || geometry.layout.cells.isEmpty()) {
            return
        }
        val extent = geometry.layout.pitchAt(lens.target)
        if (extent == 0.0) {
            return
        }
        val lead = velocityX / extent *
            (geometry.style.flingProjectionMs.coerceAtLeast(0) / 1000.0)
        val index = (lens.target + lead).roundToInt()
            .coerceIn(pressed - 1, pressed + 1)
            .coerceIn(0, lastIndex)
        if (index != pressed) {
            haptic()
            pressedIndex = index
        }
    }

    fun onUp(barLocal: Offset, timeUs: Long, commit: Boolean) {
        pointerActive = false
        val tracker = tracker
        this.tracker = null
        if (commit && tracker != null) {
            fling(tracker.velocityX().toDouble())
        }
        val index = pressedIndex
        if (index != null) {
            val wasDragging = dragging
            pressedIndex = null
            dragging = false
            dropping = true
            val target = if (commit) index else selectedIndex
            lens.springTo(target.toDouble().coerceIn(0.0, lastIndex.toDouble()), travelSpring)
            dropLift()
            if (commit) {
                if (index != selectedIndex) {
                    onSelected(index)
                } else if (!wasDragging) {
                    onReselected(index)
                }
            }
        }
        stretch.springTo(0.0, pressSpring)
        if (cursor != null) {
            cursor = Offset(barLocal.x, barLocal.y)
            showHover()
        }
        settleSwell(pressSpring)
    }

    fun cancelGesture() {
        pointerActive = false
        tracker = null
        if (pressedIndex != null) {
            pressedIndex = null
            dragging = false
            dropping = true
            lens.springTo(selectedIndex.toDouble(), travelSpring)
        }
        stretch.springTo(0.0, pressSpring)
        settleSwell(pressSpring)
    }

    // -- Hover ---------------------------------------------------------------

    fun onHover(local: Offset) {
        if (!geometry.style.hoverHighlight) {
            return
        }
        cursor = local
        showHover()
        settleSwell(settleSpring)
    }

    private fun showHover() {
        val cursor = cursor ?: return
        if (pointerActive || geometry.layout.cells.isEmpty()) {
            return
        }
        val position = positionAt(cursor.x.toDouble())
        val target = leanAt(position)
        val wasHidden = hoverShow.target == 0.0 && hoverShow.value == 0.0
        hoverAt = position
        leanContent()
        if (wasHidden) {
            hover.jumpTo(target)
        } else {
            hover.springTo(target, hoverSpring)
        }
        hoverShow.springTo(1.0, fadeSpring)
        leanLens()
    }

    fun exitHover() {
        cursor = null
        hoverShow.springTo(0.0, fadeSpring)
        hoverAt = null
        leanContent()
        leanLens()
        settleSwell(settleSpring)
    }

    private fun settleSwell(spring: SpringDescription) {
        if (pointerActive) {
            return
        }
        val target = if (cursor == null) 0.0 else HOVER_SWELL
        if (swell.target != target) {
            swell.springTo(target, spring)
        }
    }

    // -- Drawing -------------------------------------------------------------

    fun draw(scope: DrawScope, progress: Float, colors: DockColors) {
        if (progress <= 0.001f) {
            return
        }
        val g = geometry
        val canvas = scope.drawContext.canvas
        canvas.save()
        if (progress < 0.999f) {
            // AnimatedVisibility.bottomNavigation: slide the whole content
            // down, clip it at the screen's bottom edge, and fade it in, so it
            // appears to rise from below.
            val shift = g.rootHeight * (1f - progress)
            canvas.clipRect(Rect(0f, shift, g.rootWidth, g.rootHeight))
            canvas.translate(0f, shift)
            canvas.saveLayer(
                Rect(0f, 0f, g.rootWidth, g.rootHeight),
                entrancePaint.apply { alpha = progress },
            )
        }

        val barRect = g.barRect
        val swellValue = swell.value.toFloat()
        val pull = stretch.value.toFloat()
        val pressGrowthPx = g.style.pressGrowth.value * g.density
        val swell = 1f + swellValue * min(
            0.25f,
            pressGrowthPx / max(barRect.width, 1f),
        )
        val scaleX = swell * (1f + abs(pull) / max(barRect.width, 1f) * 0.5f)
        val center = barRect.center
        val radiusPx = g.style.cornerRadius.value * g.density
        // The lens is concentric with the bar: inner radius = bar radius -
        // lens inset, i.e. indicator radius + indicator margin = bar radius.
        val lensRadiusPx = (radiusPx - g.contentInset).coerceAtLeast(0f)
        val surfaceAlpha = g.style.opacity.coerceIn(0f, 1f)
        canvas.save()
        canvas.translate(center.x + pull, center.y)
        canvas.scale(scaleX, swell)
        canvas.translate(-center.x, -center.y)

        if (barRect != barPathRect || radiusPx != barPathRadiusPx) {
            superellipseSink.buildPath(barRect, radiusPx, barPath)
            barPathRect = barRect
            barPathRadiusPx = radiusPx
        }
        drawDockShadow(canvas, barPath, colors, g.density, g.style)
        barPaint.color = colors.bar.copy(alpha = colors.bar.alpha * surfaceAlpha)
        canvas.drawPath(barPath, barPaint)

        val strokeWidthPx = g.style.barStrokeWidth.value * g.density
        if (strokeWidthPx > 0f) {
            val strokeAlpha = g.style.barStrokeAlpha.coerceIn(0f, 1f)
            if (strokeAlpha > 0f) {
                barStrokePaint.color = colors.barStroke.copy(
                    alpha = colors.barStroke.alpha * strokeAlpha,
                )
                barStrokePaint.strokeWidth = strokeWidthPx
                canvas.drawPath(barPath, barStrokePaint)
            }
        }

        if (g.layout.cells.isNotEmpty()) {
            val lensValue = lens.value
            val liftValue = lift.value
            val jellyValue = jelly.value
            val rect = g.layout.lensRect(
                position = lensValue,
                stretch = jellyValue,
                height = g.contentHeight.toDouble(),
                lift = liftValue,
                out = reusableLensRect,
            )
            val lensContentPath = superellipseSink.buildPath(
                Rect(
                    left = rect.left.toFloat(),
                    top = rect.top.toFloat(),
                    right = (rect.left + rect.width).toFloat(),
                    bottom = (rect.top + rect.height).toFloat(),
                ),
                lensRadiusPx,
                lensPath,
            )

            canvas.save()
            canvas.translate(g.contentLeft, g.contentTop)

            val lifted = liftValue.coerceIn(0.0, 1.0)
            val lensBase = colors.lens.copy(alpha = colors.lens.alpha * surfaceAlpha)
            val lensColor = colors.onSurface
                .copy(alpha = (0.08 * lifted).toFloat())
                .compositeOver(lensBase)
            lensPaint.color = lensColor
            canvas.drawPath(lensContentPath, lensPaint)

            val show = hoverShow.value.coerceIn(0.0, 1.0)
            if (show > 0.0) {
                val hoverPosition = hover.value
                val width = g.layout.lensAt(hoverPosition)
                val start = g.layout.centerAt(hoverPosition) - width / 2.0
                val hoverRect = Rect(
                    left = start.toFloat(),
                    top = 0f,
                    right = (start + width).toFloat(),
                    bottom = g.contentHeight,
                )
                superellipseSink.buildPath(hoverRect, lensRadiusPx, hoverPath)
                hoverPaint.color = colors.onSurface.copy(
                    alpha = (HOVER_ALPHA * show).toFloat(),
                )
                canvas.drawPath(hoverPath, hoverPaint)
            }

            drawItems(scope, canvas, g, colors, lensContentPath, rect)
            canvas.restore()
        }

        canvas.restore()
        if (progress < 0.999f) {
            canvas.restore()
        }
        canvas.restore()
    }

    private fun drawItems(
        scope: DrawScope,
        canvas: Canvas,
        g: DockGeometry,
        colors: DockColors,
        lensContentPath: Path,
        lens: DockLayout.LensRect,
    ) {
        val height = g.contentHeight
        val scale = 1f + g.style.lensMagnify.coerceAtLeast(0f) * lift.value.toFloat()
        val lensLeft = lens.left.toFloat()
        val lensTop = lens.top.toFloat()
        val lensRight = (lens.left + lens.width).toFloat()
        val lensBottom = (lens.top + lens.height).toFloat()
        val reachTop = -g.labelInset
        val reachBottom = height + g.labelInset
        // The selected copy is scaled up inside the lens; keep the same
        // generous margin as before while that magnification is active.
        val magnifyInflate = if (scale > 1f) 24f * g.density else 0f

        if (normalTintColor != colors.icon) {
            normalTintColor = colors.icon
            normalTintFilter = ColorFilter.tint(colors.icon)
        }
        if (selectedTintColor != colors.primary) {
            selectedTintColor = colors.primary
            selectedTintFilter = ColorFilter.tint(colors.primary)
        }

        for (index in g.layout.cells.indices) {
            val cellWidth = g.layout.cells[index].toFloat()
            val cellStart = g.layout.cellStart(index).toFloat()
            if (cellWidth <= 0f) {
                continue
            }
            val shift = (parallax.getOrNull(index)?.value ?: 0.0).toFloat() * cellWidth
            val centerX = cellWidth / 2f
            val centerY = height / 2f
            val reachLeft = cellStart + min(0f, shift) - g.labelInset
            val reachRight = cellStart + max(cellWidth, shift + cellWidth) + g.labelInset
            // When the lens cannot touch this item's content, the outside and
            // inside copies would be identical; draw it once without clipping.
            val lensOverlaps = lensLeft < reachRight + magnifyInflate &&
                lensRight > reachLeft - magnifyInflate &&
                lensTop < reachBottom + magnifyInflate &&
                lensBottom > reachTop - magnifyInflate
            if (!lensOverlaps) {
                canvas.save()
                canvas.translate(cellStart + shift, 0f)
                drawItemContent(scope, canvas, g, index)
                canvas.restore()
                continue
            }

            // Draw the unselected copy outside the lens. Clipping against the
            // shared lens path avoids rebuilding an offset lens path and a
            // combined even-odd path for every item on every frame.
            canvas.save()
            canvas.clipRect(reachLeft, reachTop, reachRight, reachBottom)
            canvas.clipPath(lensContentPath, ClipOp.Difference)
            canvas.translate(cellStart + shift, 0f)
            drawItemContent(scope, canvas, g, index)
            canvas.restore()

            // The copy inside the lens is scaled up; icons and labels are
            // tinted by state.
            canvas.save()
            canvas.clipPath(lensContentPath)
            canvas.translate(
                cellStart + centerX * (1f - scale) + shift,
                centerY * (1f - scale),
            )
            canvas.scale(scale, scale)
            drawItemContent(scope, canvas, g, index, selected = true)
            canvas.restore()
        }
    }

    private fun drawItemContent(
        scope: DrawScope,
        canvas: Canvas,
        g: DockGeometry,
        index: Int,
        selected: Boolean = false,
    ) {
        val cellWidth = g.layout.cells[index].toFloat()
        val showIcons = g.style.showIcons
        val showLabels = g.style.showLabels
        val iconPart = if (showIcons) g.iconSize else 0f
        val labelPart = if (showLabels) g.labelHeight else 0f
        val gap = if (showIcons && showLabels) g.labelGap else 0f
        val groupHeight = iconPart + gap + labelPart
        val innerHeight = g.contentHeight - g.contentLift
        val groupTop = (innerHeight - groupHeight) / 2f
        if (showIcons) {
            val iconTopLeft = Offset(cellWidth / 2f - g.iconSize / 2f, groupTop)
            val content = g.destinations[index]
            val painter = if (selected) {
                content.selectedPainter ?: g.iconPainters[index]
            } else {
                g.iconPainters[index]
            }
            val iconFilter = when {
                !content.tinted -> null
                selected -> selectedTintFilter
                else -> normalTintFilter
            }
            scope.drawIcon(
                painter = painter,
                topLeft = iconTopLeft,
                side = g.iconSize,
                colorFilter = iconFilter,
            )
            drawBadge(
                scope = scope,
                canvas = canvas,
                g = g,
                index = index,
                cellWidth = cellWidth,
                groupTop = groupTop,
            )
        }
        if (showLabels) {
            val label = if (selected) {
                g.selectedLabelLayouts[index]
            } else {
                g.labelLayouts[index]
            }
            val labelTop = groupTop + iconPart + gap +
                (g.labelHeight - label.size.height) / 2f
            scope.drawText(
                textLayoutResult = label,
                topLeft = Offset(
                    (cellWidth - label.size.width) / 2f,
                    labelTop,
                ),
            )
        }
    }

    /**
     * Badges are drawn in the same coordinate space as the icon: unchanged at
     * rest, scaled with the icon inside the lens, and clipped by the lens
     * boundary together with the icon. A badge always uses its own color and
     * is never tinted by the icon accent.
     */
    private fun drawBadge(
        scope: DrawScope,
        canvas: Canvas,
        g: DockGeometry,
        index: Int,
        cellWidth: Float,
        groupTop: Float,
    ) {
        val badge = g.destinations.getOrNull(index)?.badge ?: return
        val anchorInset = with(scope) { 2.dp.toPx() }
        val centerX = cellWidth / 2f + g.iconSize / 2f - anchorInset
        val centerY = groupTop + anchorInset
        val count = badge.count
        if (count == null) {
            val dotRadius = with(scope) { 4.dp.toPx() }
            scope.drawCircle(
                color = badge.color,
                radius = dotRadius,
                center = Offset(centerX, centerY),
            )
            return
        }
        badgeTextPaint.textSize = with(scope) { 9.sp.toPx() }
        val text = if (count > 99) "99+" else count.coerceAtLeast(0).toString()
        val textWidth = badgeTextPaint.measureText(text)
        badgeTextPaint.getFontMetrics(badgeFontMetrics)
        val metrics = badgeFontMetrics
        val padding = with(scope) { 4.dp.toPx() }
        val minHeight = with(scope) { 16.dp.toPx() }
        val height = max(minHeight, metrics.descent - metrics.ascent + padding)
        val width = max(minHeight, textWidth + padding * 2f)
        scope.drawRoundRect(
            color = badge.color,
            topLeft = Offset(centerX - width / 2f, centerY - height / 2f),
            size = Size(width, height),
            cornerRadius = CornerRadius(height / 2f),
        )
        badgeTextPaint.color = if (badge.color.luminance() > 0.25f) {
            android.graphics.Color.BLACK
        } else {
            android.graphics.Color.WHITE
        }
        canvas.nativeCanvas.drawText(
            text,
            centerX,
            centerY - (metrics.ascent + metrics.descent) / 2f,
            badgeTextPaint,
        )
    }

    private fun drawDockShadow(
        canvas: Canvas,
        path: Path,
        colors: DockColors,
        density: Float,
        style: DockStyle,
    ) {
        val radiusPx = style.barShadowRadius.value * density
        val alphaScale = style.barShadowAlpha.coerceIn(0f, 1f)
        val colorAlpha = colors.shadow.alpha * alphaScale
        if (radiusPx <= 0f || colorAlpha <= 0f) {
            return
        }
        val offsetXPx = style.barShadowOffsetX.value * density
        val offsetYPx = style.barShadowOffsetY.value * density
        if (colors.dark != shadowDark ||
            density != shadowDensity ||
            colors.shadow != shadowColor ||
            radiusPx != shadowRadiusPx ||
            offsetXPx != shadowOffsetX ||
            offsetYPx != shadowOffsetY ||
            colorAlpha != shadowColorAlpha
        ) {
            val strength = if (colors.dark) 3f else 1f
            // The tight contact shadow scales with the soft outer layer.
            shadowOuterPaint.setShadowLayer(
                radiusPx,
                offsetXPx,
                offsetYPx,
                colors.shadow.copy(alpha = 0.08f * strength * colorAlpha).toArgb(),
            )
            shadowInnerPaint.setShadowLayer(
                radiusPx * 0.125f,
                offsetXPx * 0.125f,
                offsetYPx * 0.125f,
                colors.shadow.copy(alpha = 0.04f * strength * colorAlpha).toArgb(),
            )
            shadowDark = colors.dark
            shadowDensity = density
            shadowColor = colors.shadow
            shadowRadiusPx = radiusPx
            shadowOffsetX = offsetXPx
            shadowOffsetY = offsetYPx
            shadowColorAlpha = colorAlpha
        }
        val native = canvas.nativeCanvas
        native.drawPath(path.asAndroidPath(), shadowOuterPaint)
        native.drawPath(path.asAndroidPath(), shadowInnerPaint)
    }

    companion object {
        private fun emptyGeometry() = DockGeometry(
            rootWidth = 0f,
            rootHeight = 0f,
            barRect = Rect.Zero,
            contentLeft = 0f,
            contentTop = 0f,
            contentHeight = 0f,
            contentInset = 0f,
            layout = DockLayout.even(0.0, 0, 0.0, 1.0),
            destinations = emptyList(),
            iconPainters = emptyList(),
            labelLayouts = emptyList(),
            selectedLabelLayouts = emptyList(),
            labelHeight = 0f,
            labelGap = 0f,
            labelInset = 0f,
            contentLift = 0f,
            iconSize = 0f,
            density = 1f,
            touchSlop = 0f,
            slop = 0f,
            style = DockStyle(),
        )
    }
}

/** Draws any Painter (vector or bitmap) into the given rect; a null filter keeps the original colors. */
private fun DrawScope.drawIcon(
    painter: Painter,
    topLeft: Offset,
    side: Float,
    colorFilter: ColorFilter?,
) {
    translate(left = topLeft.x, top = topLeft.y) {
        with(painter) {
            draw(
                size = Size(side, side),
                colorFilter = colorFilter,
            )
        }
    }
}
