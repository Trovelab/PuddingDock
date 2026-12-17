package com.trovelab.puddingdock.demo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.trovelab.puddingdock.ui.navigation.DockBadge
import com.trovelab.puddingdock.ui.navigation.DockStyle
import com.trovelab.puddingdock.ui.navigation.navigationDockInset
import java.util.Locale
import kotlin.math.roundToInt

private val CardShape = RoundedCornerShape(26.dp)
private val ButtonShape = RoundedCornerShape(16.dp)

/** Parameter defaults; each page's "reset this page" only resets the fields it owns. */
internal val DefaultDockStyle = DockStyle()

internal fun DockStyle.resetAppearance(): DockStyle = copy(
    opacity = DefaultDockStyle.opacity,
    barHeight = DefaultDockStyle.barHeight,
    edgeMargin = DefaultDockStyle.edgeMargin,
    cornerRadius = DefaultDockStyle.cornerRadius,
    iconSize = DefaultDockStyle.iconSize,
    labelSize = DefaultDockStyle.labelSize,
    accentColor = DefaultDockStyle.accentColor,
    iconColor = DefaultDockStyle.iconColor,
    labelColor = DefaultDockStyle.labelColor,
    selectedLabelColor = DefaultDockStyle.selectedLabelColor,
    barColor = DefaultDockStyle.barColor,
    lensColor = DefaultDockStyle.lensColor,
    barStrokeWidth = DefaultDockStyle.barStrokeWidth,
    barStrokeColor = DefaultDockStyle.barStrokeColor,
    barStrokeAlpha = DefaultDockStyle.barStrokeAlpha,
    barShadowRadius = DefaultDockStyle.barShadowRadius,
    barShadowOffsetX = DefaultDockStyle.barShadowOffsetX,
    barShadowOffsetY = DefaultDockStyle.barShadowOffsetY,
    barShadowColor = DefaultDockStyle.barShadowColor,
    barShadowAlpha = DefaultDockStyle.barShadowAlpha,
    showLabels = DefaultDockStyle.showLabels,
    showIcons = DefaultDockStyle.showIcons,
)

internal fun DockStyle.resetAnimation(): DockStyle = copy(
    entryDurationMs = DefaultDockStyle.entryDurationMs,
    exitDurationMs = DefaultDockStyle.exitDurationMs,
    flingProjectionMs = DefaultDockStyle.flingProjectionMs,
    lensMagnify = DefaultDockStyle.lensMagnify,
    haptics = DefaultDockStyle.haptics,
    hoverHighlight = DefaultDockStyle.hoverHighlight,
    pressGrowth = DefaultDockStyle.pressGrowth,
    jellyStrength = DefaultDockStyle.jellyStrength,
)

/** Space reserved below the dock for page content; updates as the style changes. */
@Composable
internal fun pagePadding(style: DockStyle): PaddingValues = PaddingValues(
    start = 20.dp,
    end = 20.dp,
    top = 8.dp,
    bottom = navigationDockInset(style) + 28.dp,
)

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.SemiBold,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
    )
}

@Composable
internal fun SettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
internal fun SettingSlider(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                },
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        )
    }
}

@Composable
internal fun ResetPageButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = ButtonShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
internal fun DemoCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = cardColor(),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
internal fun CardDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
    )
}

@Composable
private fun cardColor(): Color {
    val scheme = MaterialTheme.colorScheme
    // SurfaceLevel.card: surfaceBright in light mode, surfaceContainer in dark mode.
    return if (scheme.surface.luminance() < 0.5f) {
        scheme.surfaceContainer
    } else {
        scheme.surfaceBright
    }
}

/**
 * Material palette: light mode uses the more saturated 600/700 tones, while
 * dark mode switches to the 200 tones of the same hue; black and white swap in
 * dark mode so they stay visible.
 */
internal enum class MdPaletteColor(
    val light: Color,
    val dark: Color,
) {
    Blue(Color(0xFF1E88E5), Color(0xFF90CAF9)),
    Purple(Color(0xFF8E24AA), Color(0xFFCE93D8)),
    Red(Color(0xFFE53935), Color(0xFFEF9A9A)),
    Orange(Color(0xFFF57C00), Color(0xFFFFCC80)),
    Yellow(Color(0xFFF9A825), Color(0xFFFFF59D)),
    Green(Color(0xFF43A047), Color(0xFFA5D6A7)),
    Black(Color(0xFF000000), Color(0xFFFFFFFF)),
    White(Color(0xFFFFFFFF), Color(0xFF000000));

    fun color(isDark: Boolean): Color = if (isDark) dark else light

    fun label(strings: DemoStrings): String = when (this) {
        Blue -> strings.colorBlue
        Purple -> strings.colorPurple
        Red -> strings.colorRed
        Orange -> strings.colorOrange
        Yellow -> strings.colorYellow
        Green -> strings.colorGreen
        Black -> strings.colorBlack
        White -> strings.colorWhite
    }
}

/** Foreground color on top of an accent; the threshold is tuned for text readability on switches. */
internal fun contrastOnColor(color: Color): Color =
    if (color.luminance() > 0.25f) Color.Black else Color.White

/**
 * A setting row collapsed to "title + current value + color dot"; tapping it
 * opens the shared color picker dialog.
 */
@Composable
internal fun ColorSettingRow(
    title: String,
    selectedColor: Color?,
    defaultColor: Color,
    defaultLabel: String?,
    enabled: Boolean = true,
    onSelect: (Color?) -> Unit,
) {
    val strings = LocalDemoStrings.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val currentLabel = selectedColor?.let { color ->
        MdPaletteColor.entries
            .firstOrNull { it.color(isDark) == color }
            ?.label(strings)
            ?: color.hexLabel()
    } ?: defaultLabel.orEmpty()
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { expanded = true }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            },
        )
        Text(
            text = currentLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(10.dp))
        ColorDot(
            color = selectedColor ?: defaultColor,
            selected = false,
            modifier = Modifier.size(24.dp),
        )
    }
    if (expanded) {
        ColorPickerDialog(
            title = title,
            selectedColor = selectedColor,
            defaultColor = defaultColor,
            defaultLabel = defaultLabel,
            onSelect = onSelect,
            onDismiss = { expanded = false },
        )
    }
}

/** Shared color picker for every color setting; closes immediately after a color is picked. */
@Composable
private fun ColorPickerDialog(
    title: String,
    selectedColor: Color?,
    defaultColor: Color,
    defaultLabel: String?,
    onSelect: (Color?) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalDemoStrings.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val choose: (Color?) -> Unit = { color ->
        onSelect(color)
        onDismiss()
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(Modifier.padding(24.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(18.dp))
                if (defaultLabel != null) {
                    val isDefault = selectedColor == null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clearAndSetSemantics {
                                contentDescription = defaultLabel
                                role = Role.RadioButton
                                selected = isDefault
                                onClick {
                                    choose(null)
                                    true
                                }
                            }
                            .clickable { choose(null) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ColorDot(
                            color = defaultColor,
                            selected = isDefault,
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = defaultLabel,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                            .copy(alpha = 0.4f),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MdPaletteColor.entries.chunked(4).forEach { entries ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            entries.forEach { entry ->
                                val color = entry.color(isDark)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    ColorSwatch(
                                        color = color,
                                        isSelected = selectedColor == color,
                                        label = "${entry.label(strings)} " +
                                            color.hexLabel(),
                                        onSelect = { choose(color) },
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = entry.label(strings),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.close)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(
    color: Color,
    isSelected: Boolean,
    label: String,
    onSelect: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.RadioButton
                selected = isSelected
                onClick {
                    onSelect()
                    true
                }
            }
            .clickable(onClick = onSelect),
    ) {
        ColorDot(
            color = color,
            selected = isSelected,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun ColorDot(
    color: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) {
                    scheme.onSurface
                } else {
                    scheme.outlineVariant.copy(alpha = 0.55f)
                },
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Text(
                text = "✓",
                modifier = Modifier.clearAndSetSemantics {},
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = contrastOnColor(color),
            )
        }
    }
}

private fun Color.hexLabel(): String =
    String.format(Locale.ROOT, "#%06X", toArgb() and 0xFFFFFF)

/** Language entry at the end of the header: a globe button that opens a language menu. */
@Composable
internal fun LanguageButton(
    languageMode: LanguageMode,
    onLanguageModeChange: (LanguageMode) -> Unit,
) {
    val strings = LocalDemoStrings.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Outlined.Public,
                contentDescription = strings.language,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            LanguageMenuItem(
                text = strings.languageFollowSystem,
                selected = languageMode == LanguageMode.System,
            ) {
                expanded = false
                onLanguageModeChange(LanguageMode.System)
            }
            LanguageMenuItem(
                text = strings.languageChinese,
                selected = languageMode == LanguageMode.Chinese,
            ) {
                expanded = false
                onLanguageModeChange(LanguageMode.Chinese)
            }
            LanguageMenuItem(
                text = strings.languageEnglish,
                selected = languageMode == LanguageMode.English,
            ) {
                expanded = false
                onLanguageModeChange(LanguageMode.English)
            }
        }
    }
}

@Composable
private fun LanguageMenuItem(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(text) },
        onClick = onClick,
        trailingIcon = {
            if (selected) {
                Text(
                    text = "✓",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
    )
}

