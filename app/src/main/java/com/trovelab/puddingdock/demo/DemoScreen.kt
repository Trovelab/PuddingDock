package com.trovelab.puddingdock.demo

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trovelab.puddingdock.R
import com.trovelab.puddingdock.ui.navigation.DockBadge
import com.trovelab.puddingdock.ui.navigation.DockStyle
import com.trovelab.puddingdock.ui.navigation.NavigationDock
import com.trovelab.puddingdock.ui.navigation.NavigationDockPainterDestination
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PREFS_NAME = "pudding_demo"
private const val KEY_LANGUAGE = "language"
private const val DefaultTabCount = 3
private const val MinTabCount = 2
private const val MaxTabCount = 5

/** Splits [DockStyle] into saveable primitives so parameters survive UI recreation. */
private val DockStyleSaver = listSaver<DockStyle, Any>(
    save = { style ->
        listOf(
            style.opacity,
            style.barHeight.value,
            style.edgeMargin.value,
            style.cornerRadius.value,
            style.iconSize.value,
            style.lensMagnify,
            style.pressGrowth.value,
            style.jellyStrength,
            style.flingProjectionMs,
            style.entryDurationMs,
            style.exitDurationMs,
            style.haptics,
            style.hoverHighlight,
            style.accentColor?.toArgb() ?: Int.MIN_VALUE,
            style.showLabels,
            style.showIcons,
            style.labelSize.value,
            style.labelColor?.toArgb() ?: Int.MIN_VALUE,
            style.selectedLabelColor?.toArgb() ?: Int.MIN_VALUE,
            style.iconColor?.toArgb() ?: Int.MIN_VALUE,
            style.barColor?.toArgb() ?: Int.MIN_VALUE,
            style.lensColor?.toArgb() ?: Int.MIN_VALUE,
            style.barStrokeWidth.value,
            style.barStrokeColor?.toArgb() ?: Int.MIN_VALUE,
            style.barStrokeAlpha,
            style.barShadowRadius.value,
            style.barShadowOffsetX.value,
            style.barShadowOffsetY.value,
            style.barShadowColor?.toArgb() ?: Int.MIN_VALUE,
            style.barShadowAlpha,
        )
    },
    restore = { values ->
        if (values.size < 17) {
            DefaultDockStyle
        } else {
            val accent = values[13] as Int
            DockStyle(
                opacity = values[0] as Float,
                barHeight = (values[1] as Float).dp,
                edgeMargin = (values[2] as Float).dp,
                cornerRadius = (values[3] as Float).dp,
                iconSize = (values[4] as Float).dp,
                lensMagnify = values[5] as Float,
                pressGrowth = (values[6] as Float).dp,
                jellyStrength = values[7] as Float,
                flingProjectionMs = values[8] as Int,
                entryDurationMs = values[9] as Int,
                exitDurationMs = values[10] as Int,
                haptics = values[11] as Boolean,
                hoverHighlight = values[12] as Boolean,
                accentColor = if (accent == Int.MIN_VALUE) null else Color(accent),
                showLabels = values[14] as Boolean,
                showIcons = values[15] as Boolean,
                labelSize = (values[16] as Float).sp,
                labelColor = (values.getOrNull(17) as? Int)
                    ?.takeUnless { it == Int.MIN_VALUE }
                    ?.let { Color(it) },
                selectedLabelColor = (values.getOrNull(18) as? Int)
                    ?.takeUnless { it == Int.MIN_VALUE }
                    ?.let { Color(it) },
                iconColor = (values.getOrNull(19) as? Int)
                    ?.takeUnless { it == Int.MIN_VALUE }
                    ?.let { Color(it) },
                barColor = (values.getOrNull(20) as? Int)
                    ?.takeUnless { it == Int.MIN_VALUE }
                    ?.let { Color(it) },
                lensColor = (values.getOrNull(21) as? Int)
                    ?.takeUnless { it == Int.MIN_VALUE }
                    ?.let { Color(it) },
                barStrokeWidth = ((values.getOrNull(22) as? Float) ?: DefaultDockStyle.barStrokeWidth.value).dp,
                barStrokeColor = (values.getOrNull(23) as? Int)
                    ?.takeUnless { it == Int.MIN_VALUE }
                    ?.let { Color(it) },
                barStrokeAlpha = (values.getOrNull(24) as? Float)
                    ?: DefaultDockStyle.barStrokeAlpha,
                barShadowRadius = (
                    (values.getOrNull(25) as? Float)
                        ?: DefaultDockStyle.barShadowRadius.value
                    ).dp,
                barShadowOffsetX = (
                    (values.getOrNull(26) as? Float)
                        ?: DefaultDockStyle.barShadowOffsetX.value
                    ).dp,
                barShadowOffsetY = (
                    (values.getOrNull(27) as? Float)
                        ?: DefaultDockStyle.barShadowOffsetY.value
                    ).dp,
                barShadowColor = (values.getOrNull(28) as? Int)
                    ?.takeUnless { it == Int.MIN_VALUE }
                    ?.let { Color(it) },
                barShadowAlpha = (values.getOrNull(29) as? Float)
                    ?: DefaultDockStyle.barShadowAlpha,
            )
        }
    },
)

@Composable
fun PuddingDemo(
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    var languageMode by rememberSaveable {
        mutableStateOf(LanguageMode.fromStorage(preferences.getString(KEY_LANGUAGE, null)))
    }
    val systemDark = isSystemInDarkTheme()
    val configuration = LocalConfiguration.current
    val systemIsChinese = remember(configuration) {
        configuration.locales[0].language == "zh"
    }
    val useChinese = when (languageMode) {
        LanguageMode.System -> systemIsChinese
        LanguageMode.Chinese -> true
        LanguageMode.English -> false
    }
    val strings = if (useChinese) ZhStrings else EnStrings
    val changeLanguage: (LanguageMode) -> Unit = { mode ->
        languageMode = mode
        preferences.edit().putString(KEY_LANGUAGE, mode.storageKey).apply()
    }

    var selectedIndex by rememberSaveable { mutableStateOf(0) }
    var dockIndex by rememberSaveable { mutableStateOf(selectedIndex) }
    var tabCount by rememberSaveable { mutableIntStateOf(DefaultTabCount) }
    var dockVisible by rememberSaveable { mutableStateOf(true) }
    var badgeVisible by rememberSaveable { mutableStateOf(false) }
    var badgeColorArgb by rememberSaveable {
        mutableIntStateOf(MdPaletteColor.Red.color(darkTheme).toArgb())
    }
    val badgeColor = Color(badgeColorArgb)
    var style by rememberSaveable(stateSaver = DockStyleSaver) {
        mutableStateOf(DefaultDockStyle)
    }
    val scope = rememberCoroutineScope()

    // Swap selected colors to the matching tone of the other theme so they
    // stay legible in dark mode.
    var previousDarkTheme by rememberSaveable { mutableStateOf(darkTheme) }
    LaunchedEffect(darkTheme) {
        val fromDark = previousDarkTheme
        previousDarkTheme = darkTheme
        if (fromDark == darkTheme) return@LaunchedEffect
        val mapVariant: (Color?) -> Color? = { color ->
            color?.let { current ->
                MdPaletteColor.entries
                    .firstOrNull { it.color(fromDark) == current }
                    ?.color(darkTheme)
            }
        }
        mapVariant(badgeColor)?.let { badgeColorArgb = it.toArgb() }
        style = style.copy(
            accentColor = mapVariant(style.accentColor) ?: style.accentColor,
            iconColor = mapVariant(style.iconColor) ?: style.iconColor,
            labelColor = mapVariant(style.labelColor) ?: style.labelColor,
            selectedLabelColor = mapVariant(style.selectedLabelColor)
                ?: style.selectedLabelColor,
            barColor = mapVariant(style.barColor) ?: style.barColor,
            lensColor = mapVariant(style.lensColor) ?: style.lensColor,
            barStrokeColor = mapVariant(style.barStrokeColor) ?: style.barStrokeColor,
        )
    }

    val appearanceIcon = rememberVectorPainter(Icons.Outlined.Palette)
    val animationIcon = rememberVectorPainter(Icons.Outlined.Animation)
    val badgeIcon = rememberVectorPainter(AppBadgingIcon)
    val mineIcon = painterResource(R.drawable.tab_mine_1)
    val mineSelectedIcon = painterResource(R.drawable.tab_mine_2)

    val destinations = remember(
        strings,
        badgeVisible,
        badgeColor,
        tabCount,
        appearanceIcon,
        animationIcon,
        badgeIcon,
        mineIcon,
        mineSelectedIcon,
    ) {
        val dot = if (badgeVisible) DockBadge(color = badgeColor) else null
        val count = if (badgeVisible) DockBadge(count = 12, color = badgeColor) else null
        listOf(
            NavigationDockPainterDestination(
                painter = appearanceIcon,
                label = strings.tabAppearance,
                badge = dot,
            ),
            NavigationDockPainterDestination(
                painter = animationIcon,
                label = strings.tabAnimation,
            ),
            NavigationDockPainterDestination(
                painter = badgeIcon,
                label = strings.badge,
                badge = count,
            ),
            NavigationDockPainterDestination(
                painter = mineIcon,
                label = strings.pageFour,
                selectedPainter = mineSelectedIcon,
                tinted = false,
            ),
            NavigationDockPainterDestination(
                painter = mineIcon,
                label = strings.pageFive,
                selectedPainter = mineSelectedIcon,
                tinted = false,
            ),
        ).take(tabCount)
    }
    LaunchedEffect(tabCount) {
        if (selectedIndex > tabCount - 1) {
            selectedIndex = tabCount - 1
        }
        if (dockIndex > tabCount - 1) {
            dockIndex = tabCount - 1
        }
    }
    val pageIndex = selectedIndex.coerceIn(0, destinations.lastIndex)

    // Let the new page compose and draw before the lens starts moving.
    // Otherwise page composition can freeze the dock halfway through a
    // 1 -> 3 gesture, which reads as a stutter over the middle destination.
    LaunchedEffect(selectedIndex) {
        val target = selectedIndex.coerceIn(0, destinations.lastIndex)
        if (dockIndex == target) {
            return@LaunchedEffect
        }
        withFrameNanos { }
        withFrameNanos { }
        dockIndex = target
    }

    val baseColorScheme = MaterialTheme.colorScheme
    val accent = if (dynamicColor) null else style.accentColor
    val colorScheme = if (accent == null) {
        baseColorScheme
    } else {
        baseColorScheme.withAccent(accent)
    }
    val pageColor = if (colorScheme.surface.luminance() < 0.5f) {
        colorScheme.surface
    } else {
        colorScheme.surfaceContainer
    }
    val dockStyle = if (dynamicColor) style.copy(accentColor = null) else style
    val darkSurface = baseColorScheme.surface.luminance() < 0.5f
    val defaultBarColor = if (darkSurface) {
        baseColorScheme.surfaceContainerHigh
    } else {
        baseColorScheme.surfaceBright
    }
    val defaultLensColor = if (darkSurface) {
        baseColorScheme.surfaceContainerHighest
    } else {
        baseColorScheme.surfaceContainer
    }
    val defaultBarStrokeColor = baseColorScheme.outline.copy(
        alpha = if (darkSurface) 0.32f else 0.24f,
    )

    val replay: () -> Unit = {
        if (dockVisible) {
            dockVisible = false
            scope.launch {
                delay((style.exitDurationMs + 80).toLong())
                dockVisible = true
            }
        } else {
            dockVisible = true
        }
    }

    MaterialTheme(colorScheme = colorScheme) {
        CompositionLocalProvider(LocalDemoStrings provides strings) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageColor),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    DemoHeader(
                        title = destinations[pageIndex].label,
                        languageMode = languageMode,
                        onLanguageModeChange = changeLanguage,
                    )
                    Box(Modifier.weight(1f)) {
                        when (pageIndex) {
                           0 -> AppearanceSettingsPage(
                                style = style,
                                onStyleChange = { style = it },
                                darkTheme = darkTheme,
                                onDarkThemeChange = onDarkThemeChange,
                                dynamicColor = dynamicColor,
                                onDynamicColorChange = onDynamicColorChange,
                                tabCount = tabCount,
                                onTabCountChange = { tabCount = it.coerceIn(MinTabCount, MaxTabCount) },
                                defaultAccent = baseColorScheme.primary,
                                defaultBarColor = defaultBarColor,
                                defaultLensColor = defaultLensColor,
                                defaultBarStrokeColor = defaultBarStrokeColor,
                                defaultLabelColor =
                                    baseColorScheme.onSurfaceVariant,
                                defaultSelectedLabelColor =
                                    accent ?: baseColorScheme.primary,
                                onReset = {
                                    style = style.resetAppearance()
                                    tabCount = DefaultTabCount
                                    if (selectedIndex > DefaultTabCount - 1) {
                                        selectedIndex = DefaultTabCount - 1
                                    }
                                    onDarkThemeChange(systemDark)
                                    onDynamicColorChange(false)
                                },
                            )
                            1 -> AnimationSettingsPage(
                                style = style,
                                onStyleChange = { style = it },
                                dockVisible = dockVisible,
                                onDockVisibleChange = { dockVisible = it },
                                onReplay = replay,
                                onReset = {
                                    style = style.resetAnimation()
                                    dockVisible = true
                                },
                            )
                            2 -> BadgeSettingsPage(
                                style = style,
                                badgeVisible = badgeVisible,
                                onBadgeVisibleChange = { badgeVisible = it },
                                badgeColor = badgeColor,
                                onBadgeColorChange = { badgeColorArgb = it.toArgb() },
                                onReset = {
                                    badgeVisible = false
                                    badgeColorArgb =
                                        MdPaletteColor.Red.color(darkTheme).toArgb()
                                },
                            )
                            // Destinations 4 and 5 only demonstrate the count; their pages stay blank.
                            else -> Box(Modifier.fillMaxSize())
                        }
                    }
                }

                NavigationDock(
                    destinations = destinations,
                    selectedIndex = dockIndex.coerceIn(0, destinations.lastIndex),
                    onSelected = { selectedIndex = it },
                    modifier = Modifier.align(Alignment.BottomCenter),
                    visible = dockVisible,
                    style = dockStyle,
                )
            }
        }
    }
}

@Composable
private fun DemoHeader(
    title: String,
    languageMode: LanguageMode,
    onLanguageModeChange: (LanguageMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 10.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
        LanguageButton(
            languageMode = languageMode,
            onLanguageModeChange = onLanguageModeChange,
        )
    }
}

/** Injects the accent across the demo app; container colors are derived too so switches and buttons keep a consistent hue. */
private fun ColorScheme.withAccent(accent: Color): ColorScheme {
    val container = accent.copy(alpha = 0.18f).compositeOver(surfaceContainer)
    return copy(
        primary = accent,
        onPrimary = contrastOnColor(accent),
        primaryContainer = container,
        onPrimaryContainer = contrastOnColor(container),
        inversePrimary = accent,
        secondaryContainer = container,
        onSecondaryContainer = contrastOnColor(container),
    )
}
