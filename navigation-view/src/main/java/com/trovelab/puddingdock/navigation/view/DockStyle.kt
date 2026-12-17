package com.trovelab.puddingdock.navigation.view

/**
 * Appearance and behavior of [NavigationDockView].
 *
 * This is the native-View counterpart of the Compose `DockStyle`. Dimensions
 * are expressed in dp (font size in sp) and colors are Android color integers,
 * so the whole style can be built from Java/XML without Compose types.
 *
 * Defaults match the Compose API and the stock appearance.
 */
data class DockStyle(
    /** Opacity of the bar and lens surfaces, 0.3–1. */
    val opacity: Float = 1f,
    /** Bar height in dp. */
    val barHeightDp: Float = 62f,
    /** Horizontal margin from the screen edges, in dp. */
    val edgeMarginDp: Float = 21f,
    /** Superellipse corner radius in dp; clamped to half the shortest side. */
    val cornerRadiusDp: Float = 1000f,
    /** Icon side length in dp. */
    val iconSizeDp: Float = 28f,
    /** Accent color of the selected icon; `null` uses the theme accent. */
    val accentColor: Int? = null,
    /** Whether to draw dock labels. */
    val showLabels: Boolean = true,
    /** Whether to draw dock icons. */
    val showIcons: Boolean = true,
    /** Scale applied to the selected item inside the lens. */
    val lensMagnify: Float = 0.16f,
    /** Base growth of the whole bar while pressed, in dp. */
    val pressGrowthDp: Float = 16f,
    /** Strength multiplier of the lens jelly deformation. */
    val jellyStrength: Float = 1f,
    /** Projection duration on fling release, in milliseconds. */
    val flingProjectionMs: Int = 100,
    /** Entry (rise) animation duration. */
    val entryDurationMs: Int = 300,
    /** Exit (sink) animation duration. */
    val exitDurationMs: Int = 300,
    /** Whether to trigger a light haptic tick when the selection changes. */
    val haptics: Boolean = true,
    /** Whether the lens snaps and highlights on pointer hover. */
    val hoverHighlight: Boolean = true,
    /** Label font size in sp. */
    val labelSizeSp: Float = 10f,
    /** Unselected label color; `null` uses the theme's secondary text color. */
    val labelColor: Int? = null,
    /** Selected label color; `null` uses the accent color. */
    val selectedLabelColor: Int? = null,
    /** Unselected icon tint; `null` uses the theme's secondary text color. */
    val iconColor: Int? = null,
    /** Bar background color; `null` uses the theme background color. */
    val barColor: Int? = null,
    /** Selection lens background color; `null` uses the theme-derived lens color. */
    val lensColor: Int? = null,
    /** Bar stroke width in dp; `0f` disables the stroke. Drawn centered on the bar edge. */
    val barStrokeWidthDp: Float = 0f,
    /** Bar stroke color; `null` uses a subtle theme-derived outline color. */
    val barStrokeColor: Int? = null,
    /** Opacity multiplier, 0–1, applied on top of the bar stroke color's alpha. */
    val barStrokeAlpha: Float = 1f,
    /** Blur radius of the bar drop shadow in dp; `0f` disables the shadow. */
    val barShadowRadiusDp: Float = 24f,
    /** Horizontal offset of the bar drop shadow in dp. */
    val barShadowOffsetXDp: Float = 0f,
    /** Vertical offset of the bar drop shadow in dp. */
    val barShadowOffsetYDp: Float = 8f,
    /** Bar drop shadow color; `null` uses black. */
    val barShadowColor: Int? = null,
    /** Opacity multiplier, 0–1, of the bar drop shadow; `0f` disables it. */
    val barShadowAlpha: Float = 1f,
)
