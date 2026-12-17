package com.trovelab.puddingdock.navigation.view

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Parcel
import android.os.Parcelable
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.util.Log
import android.util.TypedValue
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.animation.PathInterpolator
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withTranslation
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.customview.widget.ExploreByTouchHelper
import com.trovelab.puddingdock.core.DockLayout
import com.trovelab.puddingdock.core.FlutterVelocityTracker
import com.trovelab.puddingdock.core.SpringDescription
import com.trovelab.puddingdock.core.SpringSimulation
import com.trovelab.puddingdock.core.SuperellipsePathSink
import com.trovelab.puddingdock.core.rSuperellipsePath
import com.trovelab.puddingdock.core.rubberBand
import com.trovelab.puddingdock.core.saturate
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Native Android View implementation of PuddingDock's floating dock.
 *
 * This module does not depend on Compose. It draws the same superellipse bar,
 * spring-driven lens, drag/fling behavior, entry/exit animation, and badges as
 * the Compose `NavigationDock`, but uses a regular [View], [Canvas], and
 * [MotionEvent] pipeline.
 *
 * In XML, set the View height to `wrap_content` and place it at the bottom of
 * the screen with `android:layout_gravity="bottom"`. Page content can reserve
 * bottom space with [getDockInsetPx].
 */
class NavigationDockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    /** Java-friendly selection callback. */
    fun interface OnDestinationSelectedListener {
        fun onDestinationSelected(index: Int)
    }

    /** Invoked when the currently selected destination is tapped again. */
    fun interface OnDestinationReselectedListener {
        fun onDestinationReselected(index: Int)
    }

    private val parsed = readAttributes(context, attrs, defStyleAttr)

    private var styleValue: DockStyle = parsed.style
    private var items: List<DockItem> = parsed.destinations
    private var selectedIndexValue: Int = clampIndex(parsed.selectedIndex, items)
    private var dockVisibleValue: Boolean = parsed.visible
    private var dynamicColorValue: Boolean = parsed.dynamicColor
    private var visibilityProgress: Float = if (dockVisibleValue) 1f else 0f

    private var colors: DockColors = resolveColors()
    private var normalIconFilter = PorterDuffColorFilter(colors.icon, PorterDuff.Mode.SRC_IN)
    private var selectedIconFilter = PorterDuffColorFilter(colors.primary, PorterDuff.Mode.SRC_IN)
    private var renderItems: List<RenderItem> = loadRenderItems(items)
    private var badgeTexts: List<String?> = emptyList()

    private var selectedListener: OnDestinationSelectedListener? = null
    private var reselectedListener: OnDestinationReselectedListener? = null

    private val frameDriver = FrameDriver()
    private val controller = DockController(selectedIndexValue)
    private val accessibilityHelper = DockAccessibilityHelper()
    private val entryInterpolator = PathInterpolator(0f, 0f, 0f, 1f)
    private val exitInterpolator = PathInterpolator(0f, 0f, 0.7f, 1f)
    private var visibilityAnimator: ValueAnimator? = null

    // -- Geometry ------------------------------------------------------------

    private var rootWidth = 0f
    private var rootHeight = 0f
    private var density = resources.displayMetrics.density
    private var scaledDensity = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP,
        1f,
        resources.displayMetrics,
    )
    private val barRect = RectF()
    private var contentLeft = 0f
    private var contentTop = 0f
    private var contentWidth = 0f
    private var contentHeight = 0f
    private var contentInset = 0f
    private var contentLift = 0f
    private var dockLayout: DockLayout = DockLayout.even(0.0, 0, 0.0, 1.0)
    private var labelScale = 1f
    private var labelTextSizePx = 10f * scaledDensity
    private var labelHeight = 0f
    private var labelInset = 0f
    private var labelGap = 0f
    private var iconSize = 0f
    private var touchSlop = 0f
    private var slop = 0f
    private var displayLabels: List<String> = emptyList()
    private var lastBottomInset = 0
    private var barPathDirty = true
    private val reusableLensRect = DockLayout.LensRect(0.0, 0.0, 0.0, 0.0)

    // -- Reused drawing objects ---------------------------------------------

    private val entrancePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val barStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val lensPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hoverPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.TRANSPARENT
    }
    private val shadowInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.TRANSPARENT
    }
    private var shadowEnabled = true
    private val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }
    private val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    private val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelFontMetrics = Paint.FontMetrics()
    private val badgeFontMetrics = Paint.FontMetrics()
    private val layerBounds = RectF()
    private val barPath = Path()
    private val lensPath = Path()
    private val hoverPath = Path()
    private val superellipseSink = AndroidSuperellipseSink()

    private var activePointerId = MotionEvent.INVALID_POINTER_ID

    init {
        setBackgroundColor(Color.TRANSPARENT)
        configureShadowLayers()
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        ViewCompat.setAccessibilityDelegate(this, accessibilityHelper)
        controller.onSelected = { index -> handleControllerSelection(index) }
        controller.onReselected = { index ->
            reselectedListener?.onDestinationReselected(index)
        }
        controller.haptic = {
            if (styleValue.haptics) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
    }

    /**
     * The currently selected destination. Values are clamped to the
     * destination range. Programmatic changes do not invoke the listener.
     */
    var selectedIndex: Int
        get() = selectedIndexValue
        set(value) {
            val clamped = clampIndex(value, items)
            if (clamped == selectedIndexValue) {
                return
            }
            selectedIndexValue = clamped
            controller.selectedIndex = clamped
            controller.onGeometryChanged()
            accessibilityHelper.invalidateRoot()
            invalidate()
        }

    /** Whether the dock is shown. Setting `false` plays the exit animation. */
    var dockVisible: Boolean
        get() = dockVisibleValue
        set(value) {
            if (dockVisibleValue == value) {
                return
            }
            dockVisibleValue = value
            if (!value) {
                controller.cancelGesture()
                controller.exitHover()
            }
            animateVisibility(value)
        }

    /** Appearance and interaction parameters. */
    var dockStyle: DockStyle
        get() = styleValue
        set(value) {
            if (styleValue == value) {
                return
            }
            styleValue = value
            refreshColors()
            requestLayout()
            if (width > 0 && height > 0) {
                updateGeometry(width.toFloat(), height.toFloat())
            }
            controller.onGeometryChanged()
            accessibilityHelper.invalidateRoot()
            invalidate()
        }

    /**
     * Uses the Android 12+ wallpaper palette. When enabled, the theme accent
     * and [DockStyle.accentColor] no longer decide the selected tint.
     */
    var dynamicColor: Boolean
        get() = dynamicColorValue
        set(value) {
            if (dynamicColorValue == value) {
                return
            }
            dynamicColorValue = value
            refreshColors()
            invalidate()
        }

    /** Sets destinations. Both normal and selected icons can be PNG, WebP, or VectorDrawable. */
    fun setDestinations(vararg destinations: DockItem) {
        setDestinations(destinations.toList())
    }

    /** Sets destinations. Passing an empty list hides the dock. */
    fun setDestinations(destinations: List<DockItem>) {
        val copy = destinations.toList()
        copy.forEach { item ->
            require(item.iconRes != 0) {
                "DockItem.iconRes must reference an Android drawable resource"
            }
        }
        items = copy
        renderItems = loadRenderItems(copy)
        selectedIndexValue = clampIndex(selectedIndexValue, copy)
        controller.cancelGesture()
        controller.selectedIndex = selectedIndexValue
        requestLayout()
        if (width > 0 && height > 0) {
            updateGeometry(width.toFloat(), height.toFloat())
        }
        controller.onGeometryChanged()
        accessibilityHelper.invalidateRoot()
        invalidate()
    }

    fun getDestinations(): List<DockItem> = items

    private fun loadRenderItems(destinations: List<DockItem>): List<RenderItem> =
        destinations.map { item ->
            RenderItem(
                item = item,
                icon = loadDrawable(item.iconRes),
                selectedIcon = if (item.selectedIconRes != 0) {
                    loadDrawable(item.selectedIconRes)
                } else {
                    null
                },
            )
        }

    private fun loadDrawable(resId: Int): Drawable? =
        runCatching { resources.getDrawable(resId, context.theme) }
            .onFailure { Log.w(TAG, "Unable to load drawable resource $resId", it) }
            .getOrNull()

    fun setOnDestinationSelectedListener(listener: OnDestinationSelectedListener?) {
        selectedListener = listener
    }

    fun setOnDestinationReselectedListener(listener: OnDestinationReselectedListener?) {
        reselectedListener = listener
    }

    /**
     * Bottom space page content should reserve, in px. Call this after the View
     * is attached; when using edge-to-edge, add it to the page's bottom padding.
     */
    fun getDockInsetPx(): Int {
        val metrics = resources.displayMetrics
        val scaledLabelPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            styleValue.labelSizeSp,
            metrics,
        )
        val baseLabelPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            styleValue.labelSizeSp,
            metrics,
        )
        val extraLabelPx = max(0f, scaledLabelPx - baseLabelPx)
        val barHeightPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            styleValue.barHeightDp,
            metrics,
        )
        val edgeMarginPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            styleValue.edgeMarginDp,
            metrics,
        )
        val bottomInsetPx = ViewCompat.getRootWindowInsets(this)
            ?.getInsets(WindowInsetsCompat.Type.systemBars())
            ?.bottom ?: 0
        return (barHeightPx + extraLabelPx + max(edgeMarginPx, bottomInsetPx.toFloat()))
            .roundToInt()
    }

    // -- Measurement and layout ---------------------------------------------

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val width = when (widthMode) {
            MeasureSpec.EXACTLY, MeasureSpec.AT_MOST -> MeasureSpec.getSize(widthMeasureSpec)
            else -> suggestedMinimumWidth
        }
        val desiredHeight = if (items.isEmpty()) 0 else desiredHeightPx()
        setMeasuredDimension(width, resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) {
            return
        }
        updateGeometry(w.toFloat(), h.toFloat())
        controller.onGeometryChanged()
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        val bottom = WindowInsetsCompat.toWindowInsetsCompat(insets)
            .getInsets(WindowInsetsCompat.Type.systemBars()).bottom
        if (bottom != lastBottomInset) {
            lastBottomInset = bottom
            requestLayout()
        }
        return super.onApplyWindowInsets(insets)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshColors()
        requestLayout()
        if (width > 0 && height > 0) {
            updateGeometry(width.toFloat(), height.toFloat())
        }
        controller.onGeometryChanged()
        accessibilityHelper.invalidateRoot()
        invalidate()
    }

    private fun desiredHeightPx(): Int {
        val metrics = resources.displayMetrics
        val d = metrics.density
        val scaledLabelPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            styleValue.labelSizeSp,
            metrics,
        )
        val baseLabelPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            styleValue.labelSizeSp,
            metrics,
        )
        val bottomInsetPx = ViewCompat.getRootWindowInsets(this)
            ?.getInsets(WindowInsetsCompat.Type.systemBars())
            ?.bottom ?: 0
        val bottomMargin = max(styleValue.edgeMarginDp * d, bottomInsetPx.toFloat())
        return (
            8f * d +
                styleValue.barHeightDp * d +
                (scaledLabelPx - baseLabelPx) +
                bottomMargin
            ).roundToInt()
    }

    private fun updateGeometry(width: Float, height: Float) {
        barPathDirty = true
        rootWidth = width
        rootHeight = height
        val metrics = resources.displayMetrics
        density = metrics.density
        configureShadowLayers()
        scaledDensity = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            1f,
            metrics,
        )
        if (items.isEmpty()) {
            dockLayout = DockLayout.even(0.0, 0, 0.0, 1.0)
            displayLabels = emptyList()
            badgeTexts = emptyList()
            return
        }

        val topRoom = 8f * density
        val barPadding = 4f * density
        val edgeMargin = styleValue.edgeMarginDp * density
        val scaledLabelPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            styleValue.labelSizeSp,
            metrics,
        )
        val baseLabelPx = styleValue.labelSizeSp * density
        val barHeight = styleValue.barHeightDp * density + (scaledLabelPx - baseLabelPx)
        val count = items.size
        val availableBarWidth = max(width - edgeMargin * 2f, 0f)
        val widthCap = if (count >= DockLayout.FULL_WIDTH_COUNT) {
            440f * density - edgeMargin * 2f
        } else {
            count * 86f * density + barPadding * 4f
        }
        val barWidth = min(availableBarWidth, widthCap)
        val barLeft = (width - barWidth) / 2f
        val bottomInsetPx = ViewCompat.getRootWindowInsets(this)
            ?.getInsets(WindowInsetsCompat.Type.systemBars())
            ?.bottom ?: 0
        val bottomMargin = max(edgeMargin, bottomInsetPx.toFloat())
        val barTop = (height - bottomMargin - barHeight).coerceAtLeast(topRoom)
        barRect.set(barLeft, barTop, barLeft + barWidth, barTop + barHeight)

        contentLeft = barRect.left + barPadding
        contentTop = barRect.top + barPadding
        contentWidth = max(barWidth - barPadding * 2f, 0f)
        contentHeight = max(barHeight - barPadding * 2f, 0f)
        contentInset = barPadding
        contentLift = 1f * density
        labelInset = 2f * density
        labelGap = 1f * density
        iconSize = styleValue.iconSizeDp * density
        touchSlop = 18f * density
        slop = 8f * density
        labelHeight = styleValue.labelSizeSp * 1.2f * scaledDensity

        labelPaint.textSize = scaledLabelPx
        val naturalWidths = if (styleValue.showLabels) {
            items.map { item -> labelPaint.measureText(item.label).toDouble() }
        } else {
            List(count) { 0.0 }
        }
        dockLayout = DockLayout.compute(
            span = contentWidth.toDouble(),
            titles = naturalWidths,
            unit = density.toDouble(),
        )

        var scale = 1f
        if (styleValue.showLabels) {
            for (index in dockLayout.cells.indices) {
                val room = dockLayout.cells[index].toFloat() - labelInset * 2f
                val labelWidth = naturalWidths[index].toFloat()
                if (labelWidth > room && labelWidth > 0f) {
                    scale = min(scale, room / labelWidth)
                }
            }
        }
        labelScale = max(scale, 0.9f)
        labelTextSizePx = scaledLabelPx * labelScale
        labelPaint.textSize = labelTextSizePx
        displayLabels = if (styleValue.showLabels) {
            items.mapIndexed { index, item ->
                val room = (dockLayout.cells[index] - labelInset * 2f)
                    .coerceAtLeast(0.0)
                    .toFloat()
                TextUtils.ellipsize(
                    item.label,
                    labelPaint,
                    room,
                    TextUtils.TruncateAt.END,
                ).toString()
            }
        } else {
            emptyList()
        }
        badgeTexts = items.map { item ->
            item.badge?.count?.let { count ->
                if (count > 99) "99+" else count.coerceAtLeast(0).toString()
            }
        }
        badgeTextPaint.textSize = 9f * scaledDensity
        accessibilityHelper.invalidateRoot()
        invalidate()
    }

    // -- Visibility animation -----------------------------------------------

    private fun animateVisibility(visible: Boolean) {
        val target = if (visible) 1f else 0f
        visibilityAnimator?.cancel()
        if (visibilityProgress == target) {
            return
        }
        val durationMs = if (visible) {
            styleValue.entryDurationMs.coerceAtLeast(0)
        } else {
            styleValue.exitDurationMs.coerceAtLeast(0)
        }
        if (!isLaidOut || durationMs == 0) {
            visibilityProgress = target
            invalidate()
            return
        }
        visibilityAnimator = ValueAnimator.ofFloat(visibilityProgress, target).apply {
            duration = durationMs.toLong()
            interpolator = if (visible) entryInterpolator else exitInterpolator
            addUpdateListener {
                visibilityProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    // -- Touch and hover ----------------------------------------------------

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (items.isEmpty() || !dockVisibleValue) {
            return false
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (!isInsideHit(event.x, event.y)) {
                    return false
                }
                val pointerIndex = event.actionIndex
                activePointerId = event.getPointerId(pointerIndex)
                controller.onDown(
                    x = event.getX(pointerIndex) - barRect.left,
                    y = event.getY(pointerIndex) - barRect.top,
                    timeUs = event.eventTime * 1000L,
                )
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (activePointerId == MotionEvent.INVALID_POINTER_ID) {
                    return false
                }
                val pointerIndex = event.findPointerIndex(activePointerId)
                if (pointerIndex < 0) {
                    return true
                }
                controller.onMove(
                    x = event.getX(pointerIndex) - barRect.left,
                    y = event.getY(pointerIndex) - barRect.top,
                    timeUs = event.eventTime * 1000L,
                )
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                if (event.getPointerId(event.actionIndex) == activePointerId) {
                    controller.onUp(
                        x = event.getX(event.actionIndex) - barRect.left,
                        y = event.getY(event.actionIndex) - barRect.top,
                        timeUs = event.eventTime * 1000L,
                        commit = true,
                    )
                    activePointerId = MotionEvent.INVALID_POINTER_ID
                    performClick()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                if (activePointerId == MotionEvent.INVALID_POINTER_ID) {
                    return false
                }
                val pointerIndex = event.findPointerIndex(activePointerId)
                if (pointerIndex >= 0) {
                    controller.onUp(
                        x = event.getX(pointerIndex) - barRect.left,
                        y = event.getY(pointerIndex) - barRect.top,
                        timeUs = event.eventTime * 1000L,
                        commit = true,
                    )
                }
                activePointerId = MotionEvent.INVALID_POINTER_ID
                performClick()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                if (activePointerId != MotionEvent.INVALID_POINTER_ID) {
                    controller.cancelGesture()
                }
                activePointerId = MotionEvent.INVALID_POINTER_ID
                return true
            }
        }
        return false
    }

    private fun isInsideHit(x: Float, y: Float): Boolean =
        x >= barRect.left - slop &&
            x <= barRect.right + slop &&
            y >= barRect.top - slop &&
            y <= barRect.bottom + slop

    override fun dispatchHoverEvent(event: MotionEvent): Boolean {
        return accessibilityHelper.dispatchHoverEvent(event) ||
            super.dispatchHoverEvent(event)
    }

    override fun onHoverEvent(event: MotionEvent): Boolean {
        if (items.isEmpty() || !styleValue.hoverHighlight) {
            return false
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_ENTER,
            MotionEvent.ACTION_HOVER_MOVE,
            -> {
                if (barRect.contains(event.x, event.y)) {
                    controller.onHover(event.x - barRect.left, event.y - barRect.top)
                    return true
                }
                controller.exitHover()
            }

            MotionEvent.ACTION_HOVER_EXIT -> controller.exitHover()
        }
        return false
    }

    override fun performClick(): Boolean {
        return super.performClick()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        return accessibilityHelper.dispatchKeyEvent(event) || super.dispatchKeyEvent(event)
    }

    override fun onFocusChanged(
        gainFocus: Boolean,
        direction: Int,
        previouslyFocusedRect: Rect?,
    ) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
        accessibilityHelper.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
    }

    // -- Lifecycle -----------------------------------------------------------

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestApplyInsets()
        frameDriver.resume()
        controller.onGeometryChanged()
        accessibilityHelper.invalidateRoot()
        invalidate()
    }

    override fun onDetachedFromWindow() {
        visibilityAnimator?.cancel()
        visibilityAnimator = null
        visibilityProgress = if (dockVisibleValue) 1f else 0f
        frameDriver.pause()
        super.onDetachedFromWindow()
    }

    // -- Drawing -------------------------------------------------------------

    override fun onDraw(canvas: Canvas) {
        val progress = visibilityProgress
        if (progress <= 0.001f || items.isEmpty() || rootWidth <= 0f || rootHeight <= 0f) {
            return
        }
        canvas.save()
        if (progress < 0.999f) {
            val shift = rootHeight * (1f - progress)
            canvas.clipRect(0f, shift, rootWidth, rootHeight)
            canvas.translate(0f, shift)
            layerBounds.set(0f, 0f, rootWidth, rootHeight)
            entrancePaint.alpha = (progress.coerceIn(0f, 1f) * 255f).roundToInt()
            canvas.saveLayer(layerBounds, entrancePaint)
        }

        val swellValue = controller.swell.value.toFloat()
        val pull = controller.stretch.value.toFloat()
        val pressGrowthPx = styleValue.pressGrowthDp * density
        val swell = 1f + swellValue * min(
            0.25f,
            pressGrowthPx / max(barRect.width(), 1f),
        )
        val scaleX = swell * (1f + abs(pull) / max(barRect.width(), 1f) * 0.5f)
        val centerX = barRect.centerX()
        val centerY = barRect.centerY()
        val radiusPx = styleValue.cornerRadiusDp * density
        val lensRadiusPx = (radiusPx - contentInset).coerceAtLeast(0f)
        val surfaceAlpha = styleValue.opacity.coerceIn(0f, 1f)

        canvas.save()
        canvas.translate(centerX + pull, centerY)
        canvas.scale(scaleX, swell)
        canvas.translate(-centerX, -centerY)

        if (barPathDirty) {
            superellipseSink.buildPath(barRect, radiusPx, barPath)
            barPathDirty = false
        }
        drawDockShadow(canvas, barPath)
        barPaint.color = withAlpha(colors.bar, colors.bar.alphaFloat() * surfaceAlpha)
        canvas.drawPath(barPath, barPaint)

        val strokeWidthPx = styleValue.barStrokeWidthDp.coerceAtLeast(0f) * density
        if (strokeWidthPx > 0f) {
            val strokeAlpha = styleValue.barStrokeAlpha.coerceIn(0f, 1f)
            if (strokeAlpha > 0f) {
                barStrokePaint.strokeWidth = strokeWidthPx
                barStrokePaint.color = withAlpha(
                    colors.barStroke,
                    colors.barStroke.alphaFloat() * strokeAlpha,
                )
                canvas.drawPath(barPath, barStrokePaint)
            }
        }

        if (dockLayout.cells.isNotEmpty()) {
            val liftValue = controller.lift.value
            val jellyValue = controller.jelly.value
            val rect = dockLayout.lensRect(
                position = controller.lens.value,
                stretch = jellyValue,
                height = contentHeight.toDouble(),
                lift = liftValue,
                out = reusableLensRect,
            )
            superellipseSink.buildPath(
                left = rect.left.toFloat(),
                top = rect.top.toFloat(),
                right = (rect.left + rect.width).toFloat(),
                bottom = (rect.top + rect.height).toFloat(),
                radius = lensRadiusPx,
                path = lensPath,
            )

            canvas.withTranslation(contentLeft, contentTop) {
                val lifted = liftValue.coerceIn(0.0, 1.0)
                val lensBase = withAlpha(colors.lens, colors.lens.alphaFloat() * surfaceAlpha)
                val lensColor = ColorUtils.compositeColors(
                    withAlpha(colors.onSurface, (0.08 * lifted).toFloat()),
                    lensBase,
                )
                lensPaint.color = lensColor
                canvas.drawPath(lensPath, lensPaint)

                val show = controller.hoverShow.value.coerceIn(0.0, 1.0)
                if (show > 0.0) {
                    val hoverPosition = controller.hover.value
                    val hoverWidth = dockLayout.lensAt(hoverPosition)
                    val start = dockLayout.centerAt(hoverPosition) - hoverWidth / 2.0
                    superellipseSink.buildPath(
                        left = start.toFloat(),
                        top = 0f,
                        right = (start + hoverWidth).toFloat(),
                        bottom = contentHeight,
                        radius = lensRadiusPx,
                        path = hoverPath,
                    )
                    hoverPaint.color = withAlpha(
                        colors.onSurface,
                        (HOVER_ALPHA * show).toFloat(),
                    )
                    canvas.drawPath(hoverPath, hoverPaint)
                }

                drawItems(canvas, rect)
            }
        }

        canvas.restore()
        if (progress < 0.999f) {
            canvas.restore()
        }
        canvas.restore()
    }

    private fun drawItems(canvas: Canvas, lens: DockLayout.LensRect) {
        val height = contentHeight
        val scale = 1f + styleValue.lensMagnify.coerceAtLeast(0f) *
            controller.lift.value.toFloat()
        val lensLeft = lens.left.toFloat()
        val lensTop = lens.top.toFloat()
        val lensRight = (lens.left + lens.width).toFloat()
        val lensBottom = (lens.top + lens.height).toFloat()
        val reachTop = -labelInset
        val reachBottom = height + labelInset
        // The selected copy is scaled up inside the lens; keep the same
        // generous margin as before while that magnification is active.
        val magnifyInflate = if (scale > 1f) 24f * density else 0f

        if (styleValue.showLabels) {
            labelPaint.textSize = labelTextSizePx
            labelPaint.getFontMetrics(labelFontMetrics)
        }

        for (index in dockLayout.cells.indices) {
            val cellWidth = dockLayout.cells[index].toFloat()
            val cellStart = dockLayout.cellStart(index).toFloat()
            if (cellWidth <= 0f) {
                continue
            }
            val shift = controller.parallaxAt(index) * cellWidth
            val movedLeft = cellStart + min(0f, shift)
            val movedRight = cellStart + max(cellWidth, shift + cellWidth)
            val reachLeft = movedLeft - labelInset
            val reachRight = movedRight + labelInset
            // When the lens cannot touch this item's content, the outside and
            // inside copies would be identical; draw it once without clipping.
            val lensOverlaps = lensLeft < reachRight + magnifyInflate &&
                lensRight > reachLeft - magnifyInflate &&
                lensTop < reachBottom + magnifyInflate &&
                lensBottom > reachTop - magnifyInflate
            if (!lensOverlaps) {
                canvas.save()
                canvas.translate(cellStart + shift, 0f)
                drawItemContent(canvas, index)
                canvas.restore()
                continue
            }

            // Draw the unselected copy outside the lens. Clipping against
            // lensPath directly avoids rebuilding an offset lens path and a
            // combined even-odd path for every item on every frame.
            canvas.save()
            canvas.clipRect(reachLeft, reachTop, reachRight, reachBottom)
            canvas.clipOutPath(lensPath)
            canvas.translate(cellStart + shift, 0f)
            drawItemContent(canvas, index)
            canvas.restore()

            // The copy inside the lens is scaled up; icons and labels are
            // tinted by state.
            canvas.save()
            canvas.clipPath(lensPath)
            canvas.translate(
                cellStart + cellWidth / 2f * (1f - scale) + shift,
                height / 2f * (1f - scale),
            )
            canvas.scale(scale, scale)
            drawItemContent(canvas, index, selected = true)
            canvas.restore()
        }
    }

    private fun drawItemContent(canvas: Canvas, index: Int, selected: Boolean = false) {
        val renderItem = renderItems.getOrNull(index) ?: return
        val item = renderItem.item
        val cellWidth = dockLayout.cells[index].toFloat()
        val iconPart = if (styleValue.showIcons) iconSize else 0f
        val labelPart = if (styleValue.showLabels) labelHeight else 0f
        val gap = if (styleValue.showIcons && styleValue.showLabels) labelGap else 0f
        val groupHeight = iconPart + gap + labelPart
        val innerHeight = contentHeight - contentLift
        val groupTop = (innerHeight - groupHeight) / 2f

        if (styleValue.showIcons) {
            val drawable = if (selected) {
                renderItem.selectedIcon ?: renderItem.icon
            } else {
                renderItem.icon
            }
            if (drawable != null) {
                val side = iconSize.roundToInt().coerceAtLeast(0)
                drawable.setBounds(0, 0, side, side)
                drawable.colorFilter = when {
                    !item.tinted -> null
                    selected -> selectedIconFilter
                    else -> normalIconFilter
                }
                canvas.withTranslation(cellWidth / 2f - side / 2f, groupTop) {
                    drawable.draw(canvas)
                }
            }
            drawBadge(canvas, index, cellWidth, groupTop)
        }

        if (styleValue.showLabels) {
            val label = displayLabels.getOrNull(index) ?: return
            labelPaint.color = if (selected) {
                styleValue.selectedLabelColor ?: colors.primary
            } else {
                colors.label
            }
            val textHeight = labelFontMetrics.descent - labelFontMetrics.ascent
            val labelTop = groupTop + iconPart + gap + (labelHeight - textHeight) / 2f
            val baseline = labelTop - labelFontMetrics.ascent
            canvas.drawText(label, cellWidth / 2f, baseline, labelPaint)
        }
    }

    /**
     * Badges use the icon coordinate space, so they scale with the icon inside
     * the lens and are clipped by the lens together with the icon.
     */
    private fun drawBadge(
        canvas: Canvas,
        index: Int,
        cellWidth: Float,
        groupTop: Float,
    ) {
        val item = items.getOrNull(index) ?: return
        val badge = item.badge ?: return
        val anchorInset = 2f * density
        val centerX = cellWidth / 2f + iconSize / 2f - anchorInset
        val centerY = groupTop + anchorInset
        val count = badge.count
        if (count == null) {
            badgePaint.color = badge.color
            canvas.drawCircle(centerX, centerY, 4f * density, badgePaint)
            return
        }

        val text = badgeTexts.getOrNull(index).orEmpty()
        badgeTextPaint.getFontMetrics(badgeFontMetrics)
        val textWidth = badgeTextPaint.measureText(text)
        val padding = 4f * density
        val minHeight = 16f * density
        val height = max(
            minHeight,
            badgeFontMetrics.descent - badgeFontMetrics.ascent + padding,
        )
        val width = max(minHeight, textWidth + padding * 2f)
        badgePaint.color = badge.color
        canvas.drawRoundRect(
            centerX - width / 2f,
            centerY - height / 2f,
            centerX + width / 2f,
            centerY + height / 2f,
            height / 2f,
            height / 2f,
            badgePaint,
        )
        badgeTextPaint.color = if (ColorUtils.calculateLuminance(badge.color) > 0.25) {
            Color.BLACK
        } else {
            Color.WHITE
        }
        canvas.drawText(
            text,
            centerX,
            centerY - (badgeFontMetrics.ascent + badgeFontMetrics.descent) / 2f,
            badgeTextPaint,
        )
    }

    private fun configureShadowLayers() {
        val radiusPx = styleValue.barShadowRadiusDp.coerceAtLeast(0f) * density
        val alphaScale = styleValue.barShadowAlpha.coerceIn(0f, 1f)
        val colorAlpha = colors.shadow.alphaFloat() * alphaScale
        shadowEnabled = radiusPx > 0f && colorAlpha > 0f
        if (!shadowEnabled) {
            return
        }
        val strength = if (colors.dark) 3f else 1f
        val offsetX = styleValue.barShadowOffsetXDp * density
        val offsetY = styleValue.barShadowOffsetYDp * density
        // The tight contact shadow scales with the soft outer layer.
        shadowOuterPaint.setShadowLayer(
            radiusPx,
            offsetX,
            offsetY,
            withAlpha(colors.shadow, 0.08f * strength * colorAlpha),
        )
        shadowInnerPaint.setShadowLayer(
            radiusPx * 0.125f,
            offsetX * 0.125f,
            offsetY * 0.125f,
            withAlpha(colors.shadow, 0.04f * strength * colorAlpha),
        )
    }

    private fun drawDockShadow(canvas: Canvas, path: Path) {
        if (!shadowEnabled) {
            return
        }
        canvas.drawPath(path, shadowOuterPaint)
        canvas.drawPath(path, shadowInnerPaint)
    }

    // -- Colors --------------------------------------------------------------

    private fun refreshColors() {
        colors = resolveColors()
        configureShadowLayers()
        normalIconFilter = PorterDuffColorFilter(colors.icon, PorterDuff.Mode.SRC_IN)
        selectedIconFilter = PorterDuffColorFilter(colors.primary, PorterDuff.Mode.SRC_IN)
    }

    private fun resolveColors(): DockColors {
        val dark = (resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val fallbackOnSurface = if (dark) 0xFFE6E1E5.toInt() else 0xFF1C1B1F.toInt()
        val onSurface = opaque(themeColor(android.R.attr.textColorPrimary, fallbackOnSurface))
        val fallbackBar = if (dark) 0xFF211F26.toInt() else 0xFFFFFBFE.toInt()
        val customBar = styleValue.barColor
        val customLens = styleValue.lensColor
        val bar = customBar ?: if (dynamicColorValue && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            systemColor(
                if (dark) {
                    android.R.color.system_neutral1_900
                } else {
                    android.R.color.system_neutral1_10
                },
                fallbackBar,
            )
        } else {
            themeColor(android.R.attr.colorBackgroundFloating, fallbackBar)
        }
        val lens = customLens ?: if (
            dynamicColorValue && customBar == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        ) {
            systemColor(
                if (dark) {
                    android.R.color.system_neutral1_800
                } else {
                    android.R.color.system_neutral1_50
                },
                bar,
            )
        } else {
            ColorUtils.compositeColors(
                withAlpha(onSurface, if (dark) 0.08f else 0.05f),
                opaque(bar),
            )
        }
        val fallbackSecondary = if (dark) 0xFFCAC4D0.toInt() else 0xFF49454F.toInt()
        val secondary = themeColor(android.R.attr.textColorSecondary, fallbackSecondary)
        val defaultAccent = if (dynamicColorValue && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            systemColor(
                if (dark) {
                    android.R.color.system_accent1_200
                } else {
                    android.R.color.system_accent1_600
                },
                0xFF6750A4.toInt(),
            )
        } else {
            themeColor(android.R.attr.colorAccent, 0xFF6750A4.toInt())
        }
        val primary = styleValue.accentColor ?: defaultAccent
        val defaultStroke = withAlpha(secondary, if (dark) 0.32f else 0.24f)
        return DockColors(
            bar = customBar ?: opaque(bar),
            lens = customLens ?: opaque(lens),
            onSurface = onSurface,
            icon = styleValue.iconColor ?: secondary,
            label = styleValue.labelColor ?: secondary,
            primary = primary,
            shadow = styleValue.barShadowColor ?: Color.BLACK,
            dark = dark,
            barStroke = styleValue.barStrokeColor ?: defaultStroke,
        )
    }

    private fun themeColor(attr: Int, fallback: Int): Int {
        val a = context.obtainStyledAttributes(intArrayOf(attr))
        return try {
            if (!a.hasValue(0)) {
                fallback
            } else {
                val stateList = a.getColorStateList(0)
                if (stateList != null) stateList.defaultColor else a.getColor(0, fallback)
            }
        } catch (_: Exception) {
            fallback
        } finally {
            a.recycle()
        }
    }

    private fun systemColor(resId: Int, fallback: Int): Int {
        return try {
            context.getColor(resId)
        } catch (_: Exception) {
            fallback
        }
    }

    // -- Selection and accessibility ----------------------------------------

    private fun handleControllerSelection(index: Int) {
        selectedIndexValue = clampIndex(index, items)
        controller.selectedIndex = selectedIndexValue
        selectedListener?.onDestinationSelected(selectedIndexValue)
        accessibilityHelper.invalidateRoot()
        invalidate()
    }

    private fun performItemClick(index: Int) {
        if (items.isEmpty()) {
            return
        }
        val clamped = clampIndex(index, items)
        if (clamped == selectedIndexValue) {
            reselectedListener?.onDestinationReselected(clamped)
            return
        }
        selectedIndexValue = clamped
        controller.selectedIndex = clamped
        controller.onGeometryChanged()
        if (styleValue.haptics) {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        selectedListener?.onDestinationSelected(clamped)
        accessibilityHelper.invalidateRoot()
        invalidate()
    }

    private inner class DockAccessibilityHelper : ExploreByTouchHelper(this) {
        override fun getVirtualViewAt(x: Float, y: Float): Int {
            if (items.isEmpty() ||
                x < contentLeft ||
                x > contentLeft + contentWidth ||
                y < contentTop ||
                y > contentTop + contentHeight
            ) {
                return HOST_ID
            }
            return dockLayout.indexAt((x - contentLeft).toDouble())
                .coerceIn(0, items.lastIndex)
        }

        override fun getVisibleVirtualViews(virtualViewIds: MutableList<Int>) {
            for (index in items.indices) {
                virtualViewIds.add(index)
            }
        }

        @Suppress("DEPRECATION")
        override fun onPopulateNodeForVirtualView(
            virtualViewId: Int,
            node: AccessibilityNodeInfoCompat,
        ) {
            if (virtualViewId !in items.indices) {
                return
            }
            val item = items[virtualViewId]
            node.contentDescription = item.label
            node.className = "android.widget.TabWidget"
            node.isEnabled = true
            node.isVisibleToUser = true
            node.isClickable = true
            node.isSelected = virtualViewId == selectedIndexValue
            node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK)
            val cellStart = dockLayout.cellStart(virtualViewId).toFloat()
            val left = (contentLeft + cellStart).roundToInt()
            val top = contentTop.roundToInt()
            val right = (contentLeft + cellStart + dockLayout.cells[virtualViewId].toFloat())
                .roundToInt()
                .coerceAtLeast(left + 1)
            val bottom = (contentTop + contentHeight)
                .roundToInt()
                .coerceAtLeast(top + 1)
            node.setBoundsInParent(Rect(left, top, right, bottom))
        }

        override fun onPerformActionForVirtualView(
            virtualViewId: Int,
            action: Int,
            arguments: Bundle?,
        ): Boolean {
            if (action == AccessibilityNodeInfoCompat.ACTION_CLICK) {
                performItemClick(virtualViewId)
                return true
            }
            return false
        }
    }

    // -- State ---------------------------------------------------------------

    override fun onSaveInstanceState(): Parcelable {
        val superState = super.onSaveInstanceState()
        return SavedState(superState).apply {
            selectedIndex = this@NavigationDockView.selectedIndex
            visible = this@NavigationDockView.dockVisible
        }
    }

    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state !is SavedState) {
            super.onRestoreInstanceState(state)
            return
        }
        super.onRestoreInstanceState(state.superState)
        selectedIndexValue = clampIndex(state.selectedIndex, items)
        controller.selectedIndex = selectedIndexValue
        dockVisibleValue = state.visible
        visibilityProgress = if (dockVisibleValue) 1f else 0f
        controller.onGeometryChanged()
        accessibilityHelper.invalidateRoot()
        invalidate()
    }

    private class SavedState : BaseSavedState {
        var selectedIndex: Int = 0
        var visible: Boolean = true

        constructor(superState: Parcelable?) : super(superState)

        private constructor(source: Parcel) : super(source) {
            selectedIndex = source.readInt()
            visible = source.readInt() != 0
        }

        override fun writeToParcel(out: Parcel, flags: Int) {
            super.writeToParcel(out, flags)
            out.writeInt(selectedIndex)
            out.writeInt(if (visible) 1 else 0)
        }

        companion object {
            @JvmField
            val CREATOR: Parcelable.Creator<SavedState> =
                object : Parcelable.Creator<SavedState> {
                    override fun createFromParcel(source: Parcel): SavedState =
                        SavedState(source)

                    override fun newArray(size: Int): Array<SavedState?> =
                        arrayOfNulls(size)
                }
        }
    }

    // -- Native spring engine ------------------------------------------------

    private inner class FrameDriver : Choreographer.FrameCallback {
        private val active = mutableListOf<SpringValue>()
        private val snapshot = ArrayList<SpringValue>()
        private var scheduled = false
        private var attached = true

        fun schedule(spring: SpringValue) {
            if (!active.contains(spring)) {
                active.add(spring)
            }
            postFrame()
        }

        fun remove(spring: SpringValue) {
            active.remove(spring)
        }

        fun pause() {
            attached = false
            scheduled = false
            Choreographer.getInstance().removeFrameCallback(this)
            for (spring in active) {
                spring.freezeClock()
            }
        }

        fun resume() {
            attached = true
            if (active.isNotEmpty()) {
                postFrame()
            }
        }

        private fun postFrame() {
            if (!attached || scheduled) {
                return
            }
            scheduled = true
            Choreographer.getInstance().postFrameCallback(this)
        }

        override fun doFrame(frameTimeNanos: Long) {
            scheduled = false
            snapshot.clear()
            snapshot.addAll(active)
            for (spring in snapshot) {
                spring.step(frameTimeNanos)
            }
            active.removeAll { !it.isAnimating }
            if (active.isNotEmpty()) {
                postFrame()
            }
            invalidate()
        }
    }

    private class SpringValue(
        initial: Double,
        private val driver: FrameDriver,
        private val rest: Double = 1e-3,
    ) {
        var value: Double = initial
            private set

        private var simulation: SpringSimulation? = null
        private var spring: SpringDescription? = null
        private var targetValue: Double = initial
        private var startNanos: Long = 0L
        private var lastNanos: Long = 0L
        private var started = false
        private val listeners = mutableListOf<() -> Unit>()

        val isAnimating: Boolean
            get() = simulation != null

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

        fun springTo(target: Double, spring: SpringDescription) {
            val wasAnimating = simulation != null
            val currentVelocity = velocity
            simulation = SpringSimulation(
                spring = spring,
                start = value,
                end = target,
                initialVelocity = currentVelocity,
                distanceTolerance = rest,
                velocityTolerance = rest * kotlin.math.sqrt(spring.stiffness / spring.mass),
            )
            this.spring = spring
            targetValue = target
            if (!wasAnimating) {
                startNanos = 0L
                started = false
            } else if (started) {
                startNanos = lastNanos
            }
            driver.schedule(this)
        }

        fun jumpTo(value: Double) {
            simulation = null
            spring = null
            this.value = value
            driver.remove(this)
            notifyListeners()
        }

        fun step(nowNanos: Long) {
            val simulation = simulation ?: return
            val time: Double
            if (!started) {
                startNanos = nowNanos
                started = true
                time = 0.0
            } else {
                time = (nowNanos - startNanos) / 1_000_000_000.0
            }
            lastNanos = nowNanos
            if (simulation.isDone(time)) {
                value = targetValue
                this.simulation = null
                spring = null
            } else {
                value = simulation.x(time)
            }
            notifyListeners()
        }

        fun freezeClock() {
            if (started) {
                startNanos = lastNanos
            }
        }

        private fun notifyListeners() {
            for (listener in listeners) {
                listener()
            }
        }
    }

    private inner class DockController(initialSelected: Int) {
        var haptic: () -> Unit = {}

        val lens = SpringValue(initialSelected.toDouble(), frameDriver)
        val lift = SpringValue(0.0, frameDriver)
        val hover = SpringValue(0.0, frameDriver)
        val hoverShow = SpringValue(0.0, frameDriver)
        val swell = SpringValue(0.0, frameDriver)
        val stretch = SpringValue(0.0, frameDriver)
        val jelly = SpringValue(0.0, frameDriver, rest = JELLY_REST)
        private val parallax = mutableListOf<SpringValue>()

        var selectedIndex: Int = initialSelected
        var onSelected: (Int) -> Unit = {}
        var onReselected: (Int) -> Unit = {}

        private var pointerActive = false
        private var pressedIndex: Int? = null
        private var pressX = 0.0
        private var dragging = false
        private var dropping = false
        private var tracker: FlutterVelocityTracker? = null
        private var cursorX = 0f
        private var cursorY = 0f
        private var hasCursor = false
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

        private val lastIndex: Int get() = max(dockLayout.cells.size - 1, 0)

        fun onGeometryChanged() {
            syncParallax(items.size)
            if (items.isEmpty() || dockLayout.cells.isEmpty()) {
                return
            }
            if (!styleValue.hoverHighlight && (hasCursor || hoverAt != null)) {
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

        fun parallaxAt(index: Int): Float =
            parallax.getOrNull(index)?.value?.toFloat() ?: 0f

        private fun syncParallax(count: Int) {
            while (parallax.size > count) {
                parallax.removeAt(parallax.size - 1)
            }
            while (parallax.size < count) {
                parallax.add(SpringValue(0.0, frameDriver))
            }
        }

        private fun spineMappedX(x: Double, y: Double): Double {
            val width = barRect.width().toDouble()
            val height = barRect.height().toDouble()
            if (x >= 0.0 && x <= width && y >= 0.0 && y <= height) {
                return x
            }
            val radius = min(width, height) / 2.0
            val low = min(radius, width / 2.0)
            val high = max(width - radius, width / 2.0)
            return x.coerceIn(low, high)
        }

        private fun positionAt(localX: Double): Double {
            val position = dockLayout.positionOf(
                localX - DockLayout.BAR_PADDING * density,
            )
            val last = dockLayout.cells.size - 1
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
            if (dockLayout.cells.isEmpty()) {
                return 0
            }
            return dockLayout.indexAt(dockLayout.centerAt(position))
                .coerceIn(0, lastIndex)
        }

        private fun leanAt(position: Double): Double {
            val index = indexAt(position)
            return index + (position - index) * HOVER_MAGNET
        }

        private fun lensRest(): Double {
            val hovered = hoverAt
            if (hovered == null || indexAt(hovered) != selectedIndex) {
                return selectedIndex.toDouble().coerceIn(0.0, lastIndex.toDouble())
            }
            return leanAt(hovered)
        }

        private fun leanLens() {
            if (pressedIndex != null || dockLayout.cells.isEmpty()) {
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

        private fun wobble() {
            val velocity = lens.velocity
            val braking = max(0.0, -lens.acceleration * sign(velocity))
            val strength = styleValue.jellyStrength.coerceAtLeast(0f).toDouble()
            val target = (
                0.2 * saturate(abs(velocity) / 3.0) -
                    0.15 * saturate(braking / 25.0)
                ) * strength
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
            // The lens retracts a little more slowly than it rises, so a long
            // press ends with a visible settle instead of reading as an instant shrink.
            lift.springTo(0.0, liftReleaseSpring)
        }

        fun onDown(x: Float, y: Float, timeUs: Long) {
            pointerActive = true
            val mappedX = spineMappedX(x.toDouble(), y.toDouble())
            pressedIndex = null
            pressX = mappedX
            dragging = false
            dropping = false
            hoverShow.springTo(0.0, fadeSpring)
            hoverAt = null
            leanContent()
            swell.springTo(1.0, pressSpring)
            tracker = FlutterVelocityTracker().apply {
                addPosition(timeUs, mappedX.toFloat(), y)
            }
            if (dockLayout.cells.isEmpty()) {
                return
            }
            val position = positionAt(mappedX)
            val index = indexAt(position)
            pressedIndex = index
            lift.springTo(1.0, liftSpring)
            lens.springTo(index.toDouble(), travelSpring)
        }

        fun onMove(x: Float, y: Float, timeUs: Long) {
            tracker?.addPosition(timeUs, x, y)
            slide(x.toDouble())
        }

        private fun slide(localX: Double) {
            if (pressedIndex == null) {
                return
            }
            if (!dragging) {
                if (abs(localX - pressX) < touchSlop) {
                    return
                }
                dragging = true
            }
            val width = barRect.width().toDouble()
            val height = barRect.height().toDouble()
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
            if (!dragging || pressed == null || dockLayout.cells.isEmpty()) {
                return
            }
            val extent = dockLayout.pitchAt(lens.target)
            if (extent == 0.0) {
                return
            }
            val lead = velocityX / extent *
                (styleValue.flingProjectionMs.coerceAtLeast(0) / 1000.0)
            val index = (lens.target + lead).roundToInt()
                .coerceIn(pressed - 1, pressed + 1)
                .coerceIn(0, lastIndex)
            if (index != pressed) {
                haptic()
                pressedIndex = index
            }
        }

        fun onUp(x: Float, y: Float, timeUs: Long, commit: Boolean) {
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
                lens.springTo(
                    target.toDouble().coerceIn(0.0, lastIndex.toDouble()),
                    travelSpring,
                )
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
            if (hasCursor) {
                cursorX = x
                cursorY = y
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

        fun onHover(x: Float, y: Float) {
            if (!styleValue.hoverHighlight) {
                return
            }
            cursorX = x
            cursorY = y
            hasCursor = true
            showHover()
            settleSwell(settleSpring)
        }

        private fun showHover() {
            if (!hasCursor || pointerActive || dockLayout.cells.isEmpty()) {
                return
            }
            val position = positionAt(cursorX.toDouble())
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
            hasCursor = false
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
            val target = if (!hasCursor) 0.0 else HOVER_SWELL
            if (swell.target != target) {
                swell.springTo(target, spring)
            }
        }
    }

    private class RenderItem(
        val item: DockItem,
        val icon: Drawable?,
        val selectedIcon: Drawable?,
    )

    private class DockColors(
        val bar: Int,
        val lens: Int,
        val onSurface: Int,
        val icon: Int,
        val label: Int,
        val primary: Int,
        val shadow: Int,
        val dark: Boolean,
        val barStroke: Int,
    )

    private class AndroidSuperellipseSink : SuperellipsePathSink {
        private lateinit var path: Path

        fun buildPath(
            left: Float,
            top: Float,
            right: Float,
            bottom: Float,
            radius: Float,
            path: Path,
        ) {
            this.path = path
            rSuperellipsePath(left, top, right, bottom, radius, this)
        }

        fun buildPath(bounds: RectF, radius: Float, path: Path) {
            buildPath(bounds.left, bounds.top, bounds.right, bounds.bottom, radius, path)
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

    companion object {
        private const val OVERDRAG = 0.35
        private const val LIFT_SNAP = 0.975
        private const val LIFT_RELEASE = 0.04
        private const val JELLY_REST = 3e-3
        private const val HOVER_SWELL = 0.4
        private const val HOVER_MAGNET = 0.2
        private const val HOVER_PARALLAX = 0.5
        private const val HOVER_ALPHA = 0.08f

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
        private val liftReleaseSpring =
            SpringDescription.withDurationAndBounce(420, bounce = 0.12)
        private val travelSpring = SpringDescription.withDurationAndBounce(400, bounce = 0.15)
        private val jellySpring = SpringDescription.withDampingRatio(
            mass = 1.0,
            stiffness = 244.0,
            ratio = 0.6,
        )
        private val settleSpring = SpringDescription.withDurationAndBounce(500, bounce = 0.32)
        private val hoverSpring = SpringDescription.withDurationAndBounce(260, bounce = 0.18)
        private val fadeSpring = SpringDescription.withDurationAndBounce(200)
    }
}

// ---------------------------------------------------------------------------
// XML attributes
// ---------------------------------------------------------------------------

private const val TAG = "NavigationDockView"

private data class DockViewAttributes(
    val style: DockStyle,
    val destinations: List<DockItem>,
    val selectedIndex: Int,
    val visible: Boolean,
    val dynamicColor: Boolean,
)

private fun readAttributes(
    context: Context,
    attrs: AttributeSet?,
    defStyleAttr: Int,
): DockViewAttributes {
    val a = context.obtainStyledAttributes(
        attrs,
        R.styleable.NavigationDockView,
        defStyleAttr,
        0,
    )
    val defaults = DockStyle()
    val metrics = context.resources.displayMetrics
    val density = metrics.density
    val pxPerSp = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP,
        1f,
        metrics,
    )

    fun dimensionDp(index: Int, fallback: Float): Float {
        if (!a.hasValue(index)) return fallback
        return a.getDimension(index, 0f) / density
    }

    fun dimensionSp(index: Int, fallback: Float): Float {
        if (!a.hasValue(index)) return fallback
        return a.getDimension(index, 0f) / pxPerSp
    }

    fun colorOrNull(index: Int): Int? {
        if (!a.hasValue(index)) return null
        val value = a.peekValue(index) ?: return null
        if (value.type == TypedValue.TYPE_NULL) return null
        return a.getColor(index, 0)
    }

    try {
        val style = DockStyle(
            opacity = a.getFloat(
                R.styleable.NavigationDockView_dockOpacity,
                defaults.opacity,
            ),
            barHeightDp = dimensionDp(
                R.styleable.NavigationDockView_dockBarHeight,
                defaults.barHeightDp,
            ),
            edgeMarginDp = dimensionDp(
                R.styleable.NavigationDockView_dockEdgeMargin,
                defaults.edgeMarginDp,
            ),
            cornerRadiusDp = dimensionDp(
                R.styleable.NavigationDockView_dockCornerRadius,
                defaults.cornerRadiusDp,
            ),
            iconSizeDp = dimensionDp(
                R.styleable.NavigationDockView_dockIconSize,
                defaults.iconSizeDp,
            ),
            labelSizeSp = dimensionSp(
                R.styleable.NavigationDockView_dockLabelSize,
                defaults.labelSizeSp,
            ),
            accentColor = colorOrNull(R.styleable.NavigationDockView_dockAccentColor),
            showLabels = a.getBoolean(
                R.styleable.NavigationDockView_dockShowLabels,
                defaults.showLabels,
            ),
            showIcons = a.getBoolean(
                R.styleable.NavigationDockView_dockShowIcons,
                defaults.showIcons,
            ),
            lensMagnify = a.getFloat(
                R.styleable.NavigationDockView_dockLensMagnify,
                defaults.lensMagnify,
            ),
            pressGrowthDp = dimensionDp(
                R.styleable.NavigationDockView_dockPressGrowth,
                defaults.pressGrowthDp,
            ),
            jellyStrength = a.getFloat(
                R.styleable.NavigationDockView_dockJellyStrength,
                defaults.jellyStrength,
            ),
            flingProjectionMs = a.getInt(
                R.styleable.NavigationDockView_dockFlingProjectionMs,
                defaults.flingProjectionMs,
            ),
            entryDurationMs = a.getInt(
                R.styleable.NavigationDockView_dockEntryDurationMs,
                defaults.entryDurationMs,
            ),
            exitDurationMs = a.getInt(
                R.styleable.NavigationDockView_dockExitDurationMs,
                defaults.exitDurationMs,
            ),
            haptics = a.getBoolean(
                R.styleable.NavigationDockView_dockHaptics,
                defaults.haptics,
            ),
            hoverHighlight = a.getBoolean(
                R.styleable.NavigationDockView_dockHoverHighlight,
                defaults.hoverHighlight,
            ),
            iconColor = colorOrNull(R.styleable.NavigationDockView_dockIconColor),
            labelColor = colorOrNull(R.styleable.NavigationDockView_dockLabelColor),
            selectedLabelColor = colorOrNull(
                R.styleable.NavigationDockView_dockSelectedLabelColor,
            ),
            barColor = colorOrNull(R.styleable.NavigationDockView_dockBarColor),
            lensColor = colorOrNull(R.styleable.NavigationDockView_dockLensColor),
            barStrokeWidthDp = dimensionDp(
                R.styleable.NavigationDockView_dockBarStrokeWidth,
                defaults.barStrokeWidthDp,
            ),
            barStrokeColor = colorOrNull(
                R.styleable.NavigationDockView_dockBarStrokeColor,
            ),
            barStrokeAlpha = a.getFloat(
                R.styleable.NavigationDockView_dockBarStrokeAlpha,
                defaults.barStrokeAlpha,
            ),
            barShadowRadiusDp = dimensionDp(
                R.styleable.NavigationDockView_dockBarShadowRadius,
                defaults.barShadowRadiusDp,
            ),
            barShadowOffsetXDp = dimensionDp(
                R.styleable.NavigationDockView_dockBarShadowOffsetX,
                defaults.barShadowOffsetXDp,
            ),
            barShadowOffsetYDp = dimensionDp(
                R.styleable.NavigationDockView_dockBarShadowOffsetY,
                defaults.barShadowOffsetYDp,
            ),
            barShadowColor = colorOrNull(
                R.styleable.NavigationDockView_dockBarShadowColor,
            ),
            barShadowAlpha = a.getFloat(
                R.styleable.NavigationDockView_dockBarShadowAlpha,
                defaults.barShadowAlpha,
            ),
        )

        val labelsRes = a.getResourceId(
            R.styleable.NavigationDockView_dockLabels,
            0,
        )
        val iconsRes = a.getResourceId(
            R.styleable.NavigationDockView_dockIcons,
            0,
        )
        val selectedIconsRes = a.getResourceId(
            R.styleable.NavigationDockView_dockSelectedIcons,
            0,
        )
        val labels = if (labelsRes != 0) {
            context.resources.getStringArray(labelsRes)
        } else {
            emptyArray()
        }
        val icons = readDrawableArray(context, iconsRes)
        val selectedIcons = readDrawableArray(context, selectedIconsRes)
        if (labels.isNotEmpty() || icons.isNotEmpty()) {
            if (labels.size != icons.size) {
                Log.w(
                    TAG,
                    "dockLabels and dockIcons should have the same length; " +
                        "using the shorter one.",
                )
            }
            if (labels.isEmpty() || icons.isEmpty()) {
                Log.w(TAG, "Both dockLabels and dockIcons are required for XML destinations.")
            }
        }
        if (selectedIcons.isNotEmpty() && selectedIcons.size != icons.size) {
            Log.w(
                TAG,
                "dockSelectedIcons should match dockIcons in length; " +
                    "missing entries fall back to dockIcons.",
            )
        }
        val count = minOf(labels.size, icons.size)
        val destinations = buildList {
            for (index in 0 until count) {
                val iconRes = icons[index]
                if (iconRes == 0) {
                    Log.w(TAG, "Ignoring dockIcons[$index]: not a drawable resource.")
                } else {
                    add(
                        DockItem(
                            iconRes = iconRes,
                            label = labels[index],
                            selectedIconRes = selectedIcons.getOrNull(index) ?: 0,
                        ),
                    )
                }
            }
        }

        return DockViewAttributes(
            style = style,
            destinations = destinations,
            selectedIndex = a.getInt(
                R.styleable.NavigationDockView_dockSelectedIndex,
                0,
            ),
            visible = a.getBoolean(
                R.styleable.NavigationDockView_dockVisible,
                true,
            ),
            dynamicColor = a.getBoolean(
                R.styleable.NavigationDockView_dockDynamicColor,
                false,
            ),
        )
    } finally {
        a.recycle()
    }
}

private fun readDrawableArray(context: Context, resId: Int): List<Int> {
    if (resId == 0) {
        return emptyList()
    }
    val array = context.resources.obtainTypedArray(resId)
    return try {
        List(array.length()) { index -> array.getResourceId(index, 0) }
    } finally {
        array.recycle()
    }
}

private fun clampIndex(index: Int, destinations: List<DockItem>): Int {
    val last = destinations.lastIndex
    return if (last < 0) 0 else index.coerceIn(0, last)
}

private fun Int.alphaFloat(): Float = Color.alpha(this) / 255f

private fun withAlpha(color: Int, alpha: Float): Int =
    ColorUtils.setAlphaComponent(
        color,
        (alpha.coerceIn(0f, 1f) * 255f).roundToInt(),
    )

private fun opaque(color: Int): Int = color or 0xFF000000.toInt()
