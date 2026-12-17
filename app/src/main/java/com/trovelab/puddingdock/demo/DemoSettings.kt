package com.trovelab.puddingdock.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trovelab.puddingdock.ui.navigation.DockStyle
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Appearance: theme, surface, accent color, navigation content, size, and shape
// ---------------------------------------------------------------------------

@Composable
internal fun AppearanceSettingsPage(
    style: DockStyle,
    onStyleChange: (DockStyle) -> Unit,
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    tabCount: Int,
    onTabCountChange: (Int) -> Unit,
    defaultAccent: Color,
    defaultBarColor: Color,
    defaultLensColor: Color,
    defaultBarStrokeColor: Color,
    defaultLabelColor: Color,
    defaultSelectedLabelColor: Color,
    onReset: () -> Unit,
) {
    val s = LocalDemoStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = pagePadding(style),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionTitle(s.themeAndVisibility) }
        item {
            DemoCard(contentPadding = PaddingValues(vertical = 2.dp)) {
                SettingRow(
                    title = s.darkMode,
                    checked = darkTheme,
                    onCheckedChange = onDarkThemeChange,
                )
                CardDivider()
                SettingSlider(
                    title = s.opacity,
                    valueText = "${(style.opacity * 100).roundToInt()}%",
                    value = style.opacity,
                    valueRange = 0.3f..1f,
                    onValueChange = { onStyleChange(style.copy(opacity = it)) },
                )
                CardDivider()
                SettingRow(
                    title = s.dynamicColor,
                    checked = dynamicColor,
                    onCheckedChange = onDynamicColorChange,
                )
                CardDivider()
                ColorSettingRow(
                    title = s.barColor,
                    selectedColor = style.barColor,
                    defaultColor = defaultBarColor,
                    defaultLabel = s.themeDefault,
                    onSelect = { onStyleChange(style.copy(barColor = it)) },
                )
                CardDivider()
                ColorSettingRow(
                    title = s.lensColor,
                    selectedColor = style.lensColor,
                    defaultColor = defaultLensColor,
                    defaultLabel = s.themeDefault,
                    onSelect = { onStyleChange(style.copy(lensColor = it)) },
                )
                CardDivider()
                SettingSlider(
                    title = s.barStrokeWidth,
                    valueText = if (style.barStrokeWidth.value <= 0f) {
                        "0 dp"
                    } else {
                        "${(style.barStrokeWidth.value * 10f).roundToInt() / 10f} dp"
                    },
                    value = style.barStrokeWidth.value.coerceIn(0f, 6f),
                    valueRange = 0f..6f,
                    onValueChange = {
                        onStyleChange(style.copy(barStrokeWidth = it.dp))
                    },
                )
                CardDivider()
                ColorSettingRow(
                    title = s.barStrokeColor,
                    selectedColor = style.barStrokeColor,
                    defaultColor = defaultBarStrokeColor,
                    defaultLabel = s.themeDefault,
                    enabled = style.barStrokeWidth > 0.dp,
                    onSelect = { onStyleChange(style.copy(barStrokeColor = it)) },
                )
                CardDivider()
                SettingSlider(
                    title = s.barStrokeAlpha,
                    valueText = "${(style.barStrokeAlpha * 100).roundToInt()}%",
                    value = style.barStrokeAlpha.coerceIn(0f, 1f),
                    valueRange = 0f..1f,
                    enabled = style.barStrokeWidth > 0.dp,
                    onValueChange = {
                        onStyleChange(style.copy(barStrokeAlpha = it))
                    },
                )
                CardDivider()
                ColorSettingRow(
                    title = s.accentColor,
                    selectedColor = style.accentColor,
                    defaultColor = defaultAccent,
                    defaultLabel = s.accentDefault,
                    enabled = !dynamicColor,
                    onSelect = { onStyleChange(style.copy(accentColor = it)) },
                )
                CardDivider()
                ColorSettingRow(
                    title = s.labelColor,
                    selectedColor = style.labelColor,
                    defaultColor = defaultLabelColor,
                    defaultLabel = s.themeDefault,
                    onSelect = { onStyleChange(style.copy(labelColor = it)) },
                )
                CardDivider()
                ColorSettingRow(
                    title = s.selectedLabelColor,
                    selectedColor = style.selectedLabelColor,
                    defaultColor = defaultSelectedLabelColor,
                    defaultLabel = s.useAccent,
                    onSelect = {
                        onStyleChange(style.copy(selectedLabelColor = it))
                    },
                )
                CardDivider()
                ColorSettingRow(
                    title = s.iconColor,
                    selectedColor = style.iconColor,
                    defaultColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    defaultLabel = s.themeDefault,
                    enabled = style.showIcons,
                    onSelect = { onStyleChange(style.copy(iconColor = it)) },
                )
                CardDivider()
                SettingSlider(
                    title = s.cornerRadius,
                    valueText = if (style.cornerRadius.value >= 40f) {
                        s.capsule
                    } else {
                        "${style.cornerRadius.value.roundToInt()} dp"
                    },
                    value = style.cornerRadius.value.coerceIn(0f, 40f),
                    valueRange = 0f..40f,
                    onValueChange = { onStyleChange(style.copy(cornerRadius = it.dp)) },
                )
            }
        }
        item { SectionTitle(s.shadow) }
        item {
            DemoCard(contentPadding = PaddingValues(vertical = 2.dp)) {
                ColorSettingRow(
                    title = s.barShadowColor,
                    selectedColor = style.barShadowColor,
                    defaultColor = Color.Black,
                    defaultLabel = s.accentDefault,
                    onSelect = { onStyleChange(style.copy(barShadowColor = it)) },
                )
                CardDivider()
                SettingSlider(
                    title = s.barShadowAlpha,
                    valueText = "${(style.barShadowAlpha * 100).roundToInt()}%",
                    value = style.barShadowAlpha.coerceIn(0f, 1f),
                    valueRange = 0f..1f,
                    onValueChange = {
                        onStyleChange(style.copy(barShadowAlpha = it))
                    },
                )
                CardDivider()
                SettingSlider(
                    title = s.barShadowRadius,
                    valueText = "${style.barShadowRadius.value.roundToInt()} dp",
                    value = style.barShadowRadius.value.coerceIn(0f, 48f),
                    valueRange = 0f..48f,
                    onValueChange = {
                        onStyleChange(style.copy(barShadowRadius = it.dp))
                    },
                )
                CardDivider()
                SettingSlider(
                    title = s.barShadowOffsetX,
                    valueText = "${style.barShadowOffsetX.value.roundToInt()} dp",
                    value = style.barShadowOffsetX.value.coerceIn(-24f, 24f),
                    valueRange = -24f..24f,
                    onValueChange = {
                        onStyleChange(style.copy(barShadowOffsetX = it.dp))
                    },
                )
                CardDivider()
                SettingSlider(
                    title = s.barShadowOffsetY,
                    valueText = "${style.barShadowOffsetY.value.roundToInt()} dp",
                    value = style.barShadowOffsetY.value.coerceIn(-8f, 32f),
                    valueRange = -8f..32f,
                    onValueChange = {
                        onStyleChange(style.copy(barShadowOffsetY = it.dp))
                    },
                )
            }
        }
        item { SectionTitle(s.navigationContent) }
        item {
            DemoCard(contentPadding = PaddingValues(vertical = 2.dp)) {
                SettingRow(
                    title = s.showIcons,
                    checked = style.showIcons,
                    onCheckedChange = { onStyleChange(style.copy(showIcons = it)) },
                )
                CardDivider()
                SettingRow(
                    title = s.showLabels,
                    checked = style.showLabels,
                    onCheckedChange = { onStyleChange(style.copy(showLabels = it)) },
                )
                CardDivider()
                SettingSlider(
                    title = s.iconCount,
                    valueText = tabCount.toString(),
                    value = tabCount.toFloat(),
                    valueRange = 2f..5f,
                    steps = 2,
                    onValueChange = { onTabCountChange(it.roundToInt()) },
                )
            }
        }
        item { SectionTitle(s.size) }
        item {
            DemoCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingSlider(
                    title = s.barHeight,
                    valueText = "${style.barHeight.value.roundToInt()} dp",
                    value = style.barHeight.value,
                    valueRange = 48f..80f,
                    onValueChange = { onStyleChange(style.copy(barHeight = it.dp)) },
                )
                CardDivider()
                SettingSlider(
                    title = s.edgeMargin,
                    valueText = "${style.edgeMargin.value.roundToInt()} dp",
                    value = style.edgeMargin.value,
                    valueRange = 8f..36f,
                    onValueChange = { onStyleChange(style.copy(edgeMargin = it.dp)) },
                )
                CardDivider()
                SettingSlider(
                    title = s.iconSize,
                    valueText = "${style.iconSize.value.roundToInt()} dp",
                    value = style.iconSize.value,
                    valueRange = 20f..34f,
                    enabled = style.showIcons,
                    onValueChange = { onStyleChange(style.copy(iconSize = it.dp)) },
                )
                CardDivider()
                SettingSlider(
                    title = s.labelSize,
                    valueText = "${style.labelSize.value.roundToInt()} sp",
                    value = style.labelSize.value,
                    valueRange = 10f..16f,
                    enabled = style.showLabels,
                    onValueChange = { onStyleChange(style.copy(labelSize = it.sp)) },
                )
            }
        }
        item { ResetPageButton(s.resetPage, onReset) }
    }
}

// ---------------------------------------------------------------------------
// Animation: appearance, disappearance, feedback, and feel
// ---------------------------------------------------------------------------

@Composable
internal fun AnimationSettingsPage(
    style: DockStyle,
    onStyleChange: (DockStyle) -> Unit,
    dockVisible: Boolean,
    onDockVisibleChange: (Boolean) -> Unit,
    onReplay: () -> Unit,
    onReset: () -> Unit,
) {
    val s = LocalDemoStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = pagePadding(style),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionTitle(s.appearDisappear) }
        item {
            DemoCard(contentPadding = PaddingValues(vertical = 2.dp)) {
                SettingRow(
                    title = s.showDock,
                    checked = dockVisible,
                    onCheckedChange = onDockVisibleChange,
                )
                CardDivider()
                SettingSlider(
                    title = s.entryDuration,
                    valueText = "${style.entryDurationMs} ms",
                    value = style.entryDurationMs.toFloat(),
                    valueRange = 80f..600f,
                    onValueChange = {
                        onStyleChange(style.copy(entryDurationMs = it.roundToInt()))
                    },
                )
                CardDivider()
                SettingSlider(
                    title = s.exitDuration,
                    valueText = "${style.exitDurationMs} ms",
                    value = style.exitDurationMs.toFloat(),
                    valueRange = 80f..600f,
                    onValueChange = {
                        onStyleChange(style.copy(exitDurationMs = it.roundToInt()))
                    },
                )
            }
        }
        item { SectionTitle(s.effects) }
        item {
            DemoCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingSlider(
                    title = s.flingProjection,
                    valueText = "${style.flingProjectionMs} ms",
                    value = style.flingProjectionMs.toFloat(),
                    valueRange = 0f..250f,
                    onValueChange = {
                        onStyleChange(style.copy(flingProjectionMs = it.roundToInt()))
                    },
                )
                CardDivider()
                SettingSlider(
                    title = s.lensMagnify,
                    valueText = "+${(style.lensMagnify * 100).roundToInt()}%",
                    value = style.lensMagnify,
                    valueRange = 0f..0.4f,
                    onValueChange = { onStyleChange(style.copy(lensMagnify = it)) },
                )
            }
        }
        item { SectionTitle(s.feelAndFeedback) }
        item {
            DemoCard(contentPadding = PaddingValues(vertical = 2.dp)) {
                SettingRow(
                    title = s.haptics,
                    checked = style.haptics,
                    onCheckedChange = { onStyleChange(style.copy(haptics = it)) },
                )
                CardDivider()
                SettingRow(
                    title = s.hover,
                    checked = style.hoverHighlight,
                    onCheckedChange = { onStyleChange(style.copy(hoverHighlight = it)) },
                )
                CardDivider()
                SettingSlider(
                    title = s.pressGrowth,
                    valueText = "${style.pressGrowth.value.roundToInt()} dp",
                    value = style.pressGrowth.value,
                    valueRange = 0f..32f,
                    onValueChange = { onStyleChange(style.copy(pressGrowth = it.dp)) },
                )
                CardDivider()
                SettingSlider(
                    title = s.jelly,
                    valueText = "${(style.jellyStrength * 100).roundToInt()}%",
                    value = style.jellyStrength,
                    valueRange = 0f..2f,
                    onValueChange = { onStyleChange(style.copy(jellyStrength = it)) },
                )
            }
        }
        item {
            FilledTonalButton(
                onClick = onReplay,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(s.replay)
            }
        }
        item {
            ResetPageButton(
                text = s.resetPage,
                onClick = onReset,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Badge: visibility and color
// ---------------------------------------------------------------------------

@Composable
internal fun BadgeSettingsPage(
    style: DockStyle,
    badgeVisible: Boolean,
    onBadgeVisibleChange: (Boolean) -> Unit,
    badgeColor: Color,
    onBadgeColorChange: (Color) -> Unit,
    onReset: () -> Unit,
) {
    val s = LocalDemoStrings.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = pagePadding(style),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DemoCard(contentPadding = PaddingValues(vertical = 2.dp)) {
                SettingRow(
                    title = s.showBadge,
                    checked = badgeVisible,
                    onCheckedChange = onBadgeVisibleChange,
                )
                if (badgeVisible) {
                    CardDivider()
                    ColorSettingRow(
                        title = s.badgeColor,
                        selectedColor = badgeColor,
                        defaultColor = MdPaletteColor.Red.color(isDark),
                        defaultLabel = null,
                        onSelect = { color ->
                            if (color != null) {
                                onBadgeColorChange(color)
                            }
                        },
                    )
                }
            }
        }
        item {
            ResetPageButton(
                text = s.resetPage,
                onClick = onReset,
            )
        }
    }
}
