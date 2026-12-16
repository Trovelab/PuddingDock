package com.trovelab.puddingdock.navigation.view

/**
 * Java-friendly builder for [DockStyle].
 *
 * All dimensions are plain `float` values in dp, label size is in sp, and
 * colors are Android color integers. Every setter returns this builder;
 * parameters that are not set keep the defaults of [DockStyle], or the values
 * of the [base] style passed to the constructor.
 *
 * ```java
 * DockStyle style = new DockStyleBuilder()
 *         .barHeightDp(62f)
 *         .edgeMarginDp(21f)
 *         .cornerRadiusDp(1000f)
 *         .accentColor(getColor(R.color.accent))
 *         .build();
 * dock.setDockStyle(style);
 * ```
 */
class DockStyleBuilder @JvmOverloads constructor(base: DockStyle = DockStyle()) {

    private var opacityValue = base.opacity
    private var barHeightDpValue = base.barHeightDp
    private var edgeMarginDpValue = base.edgeMarginDp
    private var cornerRadiusDpValue = base.cornerRadiusDp
    private var iconSizeDpValue = base.iconSizeDp
    private var accentColorValue = base.accentColor
    private var showLabelsValue = base.showLabels
    private var showIconsValue = base.showIcons
    private var lensMagnifyValue = base.lensMagnify
    private var pressGrowthDpValue = base.pressGrowthDp
    private var jellyStrengthValue = base.jellyStrength
    private var flingProjectionMsValue = base.flingProjectionMs
    private var entryDurationMsValue = base.entryDurationMs
    private var exitDurationMsValue = base.exitDurationMs
    private var hapticsValue = base.haptics
    private var hoverHighlightValue = base.hoverHighlight
    private var labelSizeSpValue = base.labelSizeSp
    private var labelColorValue = base.labelColor
    private var selectedLabelColorValue = base.selectedLabelColor
    private var iconColorValue = base.iconColor
    private var barColorValue = base.barColor
    private var lensColorValue = base.lensColor

    /** Opacity of the bar and lens surfaces. */
    fun opacity(value: Float) = apply { opacityValue = value }

    /** Bar height in dp. */
    fun barHeightDp(value: Float) = apply { barHeightDpValue = value }

    /** Horizontal margin from the screen edges, in dp. */
    fun edgeMarginDp(value: Float) = apply { edgeMarginDpValue = value }

    /** Superellipse corner radius in dp. */
    fun cornerRadiusDp(value: Float) = apply { cornerRadiusDpValue = value }

    /** Icon side length in dp. */
    fun iconSizeDp(value: Float) = apply { iconSizeDpValue = value }

    /** Selected icon tint as an Android color integer. */
    fun accentColor(color: Int) = apply { accentColorValue = color }

    /** Clears [accentColor], falling back to the theme accent color. */
    fun clearAccentColor() = apply { accentColorValue = null }

    /** Whether to draw dock labels. */
    fun showLabels(value: Boolean) = apply { showLabelsValue = value }

    /** Whether to draw dock icons. */
    fun showIcons(value: Boolean) = apply { showIconsValue = value }

    /** Scale applied to the selected item inside the lens. */
    fun lensMagnify(value: Float) = apply { lensMagnifyValue = value }

    /** Base growth of the whole bar while pressed, in dp. */
    fun pressGrowthDp(value: Float) = apply { pressGrowthDpValue = value }

    /** Strength multiplier of the lens jelly deformation. */
    fun jellyStrength(value: Float) = apply { jellyStrengthValue = value }

    /** Projection duration on fling release, in milliseconds. */
    fun flingProjectionMs(value: Int) = apply { flingProjectionMsValue = value }

    /** Entry animation duration in milliseconds. */
    fun entryDurationMs(value: Int) = apply { entryDurationMsValue = value }

    /** Exit animation duration in milliseconds. */
    fun exitDurationMs(value: Int) = apply { exitDurationMsValue = value }

    /** Whether to trigger haptic feedback when the selection changes. */
    fun haptics(value: Boolean) = apply { hapticsValue = value }

    /** Whether the lens snaps and highlights on pointer hover. */
    fun hoverHighlight(value: Boolean) = apply { hoverHighlightValue = value }

    /** Label font size in sp. */
    fun labelSizeSp(value: Float) = apply { labelSizeSpValue = value }

    /** Unselected label color as an Android color integer. */
    fun labelColor(color: Int) = apply { labelColorValue = color }

    /** Clears [labelColor], falling back to the theme color. */
    fun clearLabelColor() = apply { labelColorValue = null }

    /** Selected label color as an Android color integer. */
    fun selectedLabelColor(color: Int) = apply { selectedLabelColorValue = color }

    /** Clears [selectedLabelColor], falling back to the accent color. */
    fun clearSelectedLabelColor() = apply { selectedLabelColorValue = null }

    /** Unselected icon tint as an Android color integer. */
    fun iconColor(color: Int) = apply { iconColorValue = color }

    /** Clears [iconColor], falling back to the theme color. */
    fun clearIconColor() = apply { iconColorValue = null }

    /** Bar background color as an Android color integer. */
    fun barColor(color: Int) = apply { barColorValue = color }

    /** Clears [barColor], falling back to the theme background color. */
    fun clearBarColor() = apply { barColorValue = null }

    /** Selection lens background color as an Android color integer. */
    fun lensColor(color: Int) = apply { lensColorValue = color }

    /** Clears [lensColor], falling back to the theme-derived lens color. */
    fun clearLensColor() = apply { lensColorValue = null }

    /** Creates the configured [DockStyle]. */
    fun build(): DockStyle = DockStyle(
        opacity = opacityValue,
        barHeightDp = barHeightDpValue,
        edgeMarginDp = edgeMarginDpValue,
        cornerRadiusDp = cornerRadiusDpValue,
        iconSizeDp = iconSizeDpValue,
        accentColor = accentColorValue,
        showLabels = showLabelsValue,
        showIcons = showIconsValue,
        lensMagnify = lensMagnifyValue,
        pressGrowthDp = pressGrowthDpValue,
        jellyStrength = jellyStrengthValue,
        flingProjectionMs = flingProjectionMsValue,
        entryDurationMs = entryDurationMsValue,
        exitDurationMs = exitDurationMsValue,
        haptics = hapticsValue,
        hoverHighlight = hoverHighlightValue,
        labelSizeSp = labelSizeSpValue,
        labelColor = labelColorValue,
        selectedLabelColor = selectedLabelColorValue,
        iconColor = iconColorValue,
        barColor = barColorValue,
        lensColor = lensColorValue,
    )
}
