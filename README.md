# PuddingDock

[![JitPack](https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fapi.github.com%2Frepos%2FTrovelab%2FPuddingDock%2Freleases%2Flatest&query=%24.tag_name&label=JitPack&color=blue)](https://jitpack.io/#Trovelab/PuddingDock)
[![Compose Demo APK](https://img.shields.io/badge/Compose%20Demo-APK%20Download-brightgreen?logo=android)](https://github.com/Trovelab/PuddingDock/releases/download/1.0.2/PuddingDock-Compose-Demo-1.0.2.apk)

A Bottom Navigation Bar featuring a Material Design aesthetic combined with
iOS-style animations.

PuddingDock is a reusable Android floating bottom-navigation library. The
same implementation is available through two APIs:

- **Jetpack Compose** — `NavigationDock`.
- **Kotlin/Java + XML** — `NavigationDockView`, an XML-inflatable native
  `android.view.View`. It does not use Compose and does not require Compose in
  the host app.

Source and releases: [github.com/Trovelab/PuddingDock](https://github.com/Trovelab/PuddingDock).
[简体中文说明](README.zh-CN.md)

## Showcase

<p align="center">
  <img src="docs/demo.gif" width="360" alt="Animated PuddingDock demo" />
  <br />
  <img src="docs/styles.jpg" width="560" alt="PuddingDock style variations" />
</p>

## Features

- Liquid-glass behavior: capsule superellipse, spring-driven liquid lens,
  press growth, drag, fling, entry/exit animations, and haptic feedback.
- Compose and native XML/Java APIs that render the same dock.
- Live styling through the Compose `DockStyle`, the native `DockStyle` and
  `DockStyleBuilder`, or `app:dock…` XML attributes.
- Caller-provided icons and labels; PNG, WebP, vector drawables, or any Compose
  `Painter`; an optional separate selected-state icon and optional
  original-color rendering; no built-in icons or fixed destination count.
- A small pure-Kotlin core (`navigation-core`) shared by both implementations:
  springs, velocity tracking, superellipse geometry, and dock layout.
- Dots or numbered pills as per-destination badges; badges scale with their icon
  inside the lens.
- Accessible tabs, selected-state semantics, and an `onReselected` callback.
- Supports Android 9 (API 28) and newer.

## Requirements

- Android 9 (API 28) or newer.
- Compose API: Jetpack Compose.
- XML / Java API: a normal `Activity`, `AppCompatActivity`, `Fragment`, or any
  other `View` host. No `ComponentActivity`, `ViewTreeLifecycleOwner`, or
  Compose dependency is required.
- Built with Kotlin 2.2.10; the Compose module uses Compose BOM 2026.02.01. The
  library uses `compileSdk = 37` and `minSdk = 28`.

### Modules

- `navigation-core` — pure Kotlin algorithms: spring simulation, Flutter
  velocity tracking, superellipse paths, and dock layout. It does not depend on
  Android or Compose.
- `navigation` — Jetpack Compose UI (`NavigationDock`). It depends on Compose
  Runtime, UI, Foundation, Material 3, and `navigation-core`.
- `navigation-view` — native `NavigationDockView`. It depends on AndroidX Core
  and CustomView plus `navigation-core`, and has no Compose dependency.

Use one API on its own or both in the same app. `navigation-view` does not bring
in the Compose implementation.

## Installation

PuddingDock is published on JitPack. The current release is `1.0.2`; later
releases use their Git tag as the version. See the
[JitPack page](https://jitpack.io/#Trovelab/PuddingDock/1.0.2) for the
published artifacts.

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

// app/build.gradle.kts
dependencies {
    // Compose API
    implementation("com.github.Trovelab.PuddingDock:navigation:1.0.2")
    // Native XML / Java API (no Compose dependency)
    // implementation("com.github.Trovelab.PuddingDock:navigation-view:1.0.2")
}
```

`navigation-core` is resolved transitively by both APIs, so it does not need a
separate dependency declaration.

## Compose API

The Compose types live in `com.trovelab.puddingdock.ui.navigation`.

Place the dock at the bottom of a `Box` and reserve space for it with
`navigationDockInset`:

```kotlin
@Composable
fun HomeScreen() {
    var selected by rememberSaveable { mutableStateOf(0) }
    val destinations = remember {
        listOf(
            NavigationDockDestination(Icons.Outlined.Home, "Home"),
            NavigationDockDestination(Icons.Outlined.Search, "Search"),
            NavigationDockDestination(Icons.Outlined.Settings, "Settings"),
        )
    }
    val style = remember { DockStyle() }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                bottom = navigationDockInset(style) + 16.dp,
            ),
        ) {
            items(40) { index ->
                Text("Row $index", modifier = Modifier.padding(24.dp))
            }
        }
        NavigationDock(
            destinations = destinations,
            selectedIndex = selected,
            onSelected = { selected = it },
            modifier = Modifier.align(Alignment.BottomCenter),
            style = style,
        )
    }
}
```

```kotlin
@Composable
fun NavigationDock(
    destinations: List<NavigationDockDestination>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    onReselected: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    style: DockStyle = DockStyle(),
)
```

- `selectedIndex` is hoisted state; the dock clamps it to the destination range.
- `onSelected` fires after a tap or committed drag release when the selection
  changes.
- `onReselected` fires when the active destination is tapped again, but not when
  a drag ends on it.
- `visible = false` plays the exit animation and removes the touch surface.
- The dock fills the available width and centers a width-capped bar. Place it at
  `Alignment.BottomCenter`.
- Every destination is exposed as a tab with its label, selected state, and click
  action.

For PNG, WebP, or any other Compose `Painter`, build a list of
`NavigationDockPainterDestination` and pass it to the same `NavigationDock`:

```kotlin
val destinations = listOf(
    NavigationDockPainterDestination(
        painter = painterResource(R.drawable.ic_home),
        label = "Home",
    ),
    NavigationDockPainterDestination(
        painter = painterResource(R.drawable.ic_search),
        label = "Search",
        selectedPainter = painterResource(R.drawable.ic_search_selected),
        tinted = false,
    ),
)
NavigationDock(
    destinations = destinations,
    selectedIndex = selected,
    onSelected = { selected = it },
)
```

`selectedPainter` is used while the destination is inside the lens. Icons are
tinted with the dock's normal or accent color by default; `tinted = false`
keeps the painter's original colors in both states.

## Kotlin/Java + XML API

The View types live in `com.trovelab.puddingdock.navigation.view`.

`NavigationDockView` is a native `View` that inflates from XML and draws the
dock with `Canvas`, `Path`, and `MotionEvent`. It uses the same shared spring,
layout, and superellipse code as the Compose API, but the host does not need
Compose, a Compose compiler, or a `ComponentActivity`.

```xml
<com.trovelab.puddingdock.navigation.view.NavigationDockView
    android:id="@+id/navigation_dock"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_gravity="bottom"
    app:dockBarHeight="62dp"
    app:dockEdgeMargin="21dp"
    app:dockCornerRadius="1000dp"
    app:dockBarColor="@color/bar"
    app:dockLensColor="@color/lens"
    app:dockBarStrokeWidth="1dp"
    app:dockBarStrokeColor="@color/stroke"
    app:dockBarStrokeAlpha="0.6"
    app:dockBarShadowRadius="24dp"
    app:dockBarShadowOffsetY="8dp"
    app:dockBarShadowColor="@color/shadow"
    app:dockBarShadowAlpha="0.8"
    app:dockAccentColor="@color/accent"
    app:dockIconColor="@color/icon"
    app:dockLabelColor="@color/label"
    app:dockSelectedLabelColor="@color/label_selected"
    app:dockLabels="@array/dock_labels"
    app:dockIcons="@array/dock_icons"
    app:dockSelectedIcons="@array/dock_selected_icons" />
```

`dockLabels` and `dockIcons` are optional parallel arrays; icons can be PNG,
WebP, or VectorDrawable resources. `dockSelectedIcons` is an optional parallel
array for the selected state; a missing or `0` entry falls back to `dockIcons`.
Omit them when setting destinations from Kotlin or Java. XML array icons use the
tinting path; for full-color assets, pass `DockItem(..., tinted = false)` from
code instead.

```java
NavigationDockView dock = findViewById(R.id.navigation_dock);

// Start from the XML style and change only the values set here.
dock.setDockStyle(new DockStyleBuilder(dock.getDockStyle())
        .iconColor(getColor(R.color.dock_icon))
        .selectedLabelColor(getColor(R.color.dock_accent))
        .labelSizeSp(10f)
        .build());

dock.setDestinations(
        new DockItem.Builder(R.drawable.ic_home, getString(R.string.home)).build(),
        new DockItem.Builder(R.drawable.ic_search, getString(R.string.search))
                .badge(new DockItemBadge(12))
                .build(),
        new DockItem.Builder(R.drawable.ic_settings, getString(R.string.settings)).build()
);
dock.setOnDestinationSelectedListener(this::showPage);
dock.setOnDestinationReselectedListener(index -> scrollView.smoothScrollTo(0, 0));

ViewCompat.setOnApplyWindowInsetsListener(scrollView, (view, insets) -> {
    Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
    int side = dp(24);
    view.setPadding(side, bars.top + side, side,
            dock.getDockInsetPx() + side);
    return insets;
});
```

`DockStyleBuilder` is a Java-friendly builder for the native `DockStyle`:
dimensions are plain `float` values in dp, label size is in sp, and colors are
Android color integers. Every native `DockStyle` field has a matching builder
method; the optional constructor argument copies an existing style first. Call
`clearBarColor()`, `clearLensColor()`, `clearBarStrokeColor()`,
`clearBarShadowColor()`, `clearAccentColor()`, `clearLabelColor()`,
`clearSelectedLabelColor()`, or `clearIconColor()` to restore the
theme-derived color.

`DockItem.Builder` is optional; the `DockItem` constructor remains available.

### View API

- `setDestinations(vararg DockItem)` and `setDestinations(List<DockItem>)`.
- `getDestinations()` returns the current destination list.
- `DockItem.selectedIconRes` supplies a selected-state drawable; `0` reuses
  `iconRes`.
- `DockItem.tinted` defaults to `true`; pass `false` to keep a PNG/WebP's
  original colors in both states. `DockItem.Builder` exposes the same options
  with named setters.
- `selectedIndex`, `dockVisible`, `dockStyle`, and `dynamicColor` are properties
  with Java getters/setters; `selectedIndex`, `dockVisible`, and `dynamicColor`
  can also be set in XML with `app:dockSelectedIndex`, `app:dockVisible`, and
  `app:dockDynamicColor`. Programmatic `selectedIndex` changes do not fire the
  selection listener.
- `setOnDestinationSelectedListener` and
  `setOnDestinationReselectedListener` are optional SAM interfaces.
- `getDockInsetPx()` returns the bottom space to reserve, in pixels, using the
  same calculation as `navigationDockInset`. Call it after the View is attached.
- Selected index and visibility are saved in the View's instance state.
- All `DockStyle` fields have `app:dock…` XML attributes and matching
  `DockStyleBuilder` methods. See
  [`attrs.xml`](navigation-view/src/main/res/values/attrs.xml) for the full list.

The native View resolves its light/dark colors from the host theme:
`android:colorAccent`, `android:colorBackgroundFloating`, and the primary and
secondary text colors. `dockBarColor` and `dockLensColor` override the bar and
lens backgrounds; `dockBarStrokeColor` overrides the default theme outline
stroke, and `dockBarStrokeAlpha` multiplies its opacity. `dockBarShadowColor`
overrides the default black shadow and `dockBarShadowAlpha` multiplies its
opacity; the default shadow is stronger in dark theme. `dockAccentColor`
overrides the selected icon tint. When
explicit colors are not set, `dockDynamicColor="true"` uses the Android 12+
system wallpaper palette instead of the theme colors. No Material 3 theme is
required.

## Destinations and badges

Compose destinations use an `ImageVector`, or a `Painter` through
`NavigationDockPainterDestination`. XML/Java destinations accept PNG, WebP, and
VectorDrawable resources. The painter destination and `DockItem` can also take
a selected-state icon (`selectedPainter` / `selectedIconRes`), shown while the
item is inside the lens.

By default, all icon types are drawn as alpha masks and tinted with the dock's
icon color, so PNG and WebP assets should have a transparent background and a
single-color shape. Set `tinted = false` on a painter destination or `DockItem`
to draw the asset in its original colors instead; the label still uses the
selected tint. XML arrays always use the tinted path.

```kotlin
NavigationDockDestination(
    icon = Icons.Outlined.Home,
    label = "Home",
    badge = DockBadge(count = 12, color = Color(0xFF1E88E5)),
)
```

```java
new DockItem(
        R.drawable.ic_home,
        getString(R.string.home),
        new DockItemBadge(12, getColor(R.color.badge))
);
```

- `badge = null` draws nothing.
- A `DockBadge` or `DockItemBadge` with `count = null` draws a dot.
- A numeric count draws a pill; values above 99 render as `99+`.
- Badge colors are supplied per destination.
- Labels are ordinary strings from the caller, so they can come from localized
  resources.
- Compose callers can use Material Icons by adding
  `androidx.compose.material:material-icons-extended`, or supply any
  `ImageVector` or `Painter`.

## `DockStyle`

All defaults match the stock appearance. The Compose API uses `Dp`, `TextUnit`,
and `Color`; the native API uses `barHeightDp`, `edgeMarginDp`,
`cornerRadiusDp`, `iconSizeDp`, `pressGrowthDp`, `labelSizeSp`,
`barStrokeWidthDp`, `barShadowRadiusDp`, `barShadowOffsetXDp`, and
`barShadowOffsetYDp` with `Float` dp/sp values, and Android color integers.
Other property names are the same in both APIs.

| Property | Default | Description |
| --- | --- | --- |
| `opacity` | `1f` | Opacity of the bar and lens surfaces. |
| `barColor` | `null` | Background color of the bar; `null` uses the theme surface color. |
| `lensColor` | `null` | Background color of the selection lens; `null` uses the theme surface color. |
| `barStrokeWidth` / `barStrokeWidthDp` | `0.dp` | Width of the bar stroke; `0` disables it. Drawn centered on the bar edge and scales with the bar. |
| `barStrokeColor` | `null` | Bar stroke color; `null` uses a subtle theme outline color (`outline` in Compose, secondary text color in the native View). |
| `barStrokeAlpha` | `1f` | Opacity multiplier (0–1) for the stroke, applied on top of the stroke color's alpha; independent of the surface `opacity`. |
| `barShadowRadius` / `barShadowRadiusDp` | `24.dp` | Blur radius of the bar drop shadow; `0` disables the shadow. The tight contact-shadow layer scales with this value. |
| `barShadowOffsetX` / `barShadowOffsetXDp` | `0.dp` | Horizontal offset of the bar drop shadow. |
| `barShadowOffsetY` / `barShadowOffsetYDp` | `8.dp` | Vertical offset of the bar drop shadow. |
| `barShadowColor` | `null` | Bar drop shadow color; `null` uses black. The default shadow strength is higher in dark theme. |
| `barShadowAlpha` | `1f` | Opacity multiplier (0–1) for the shadow, applied on top of the shadow color's alpha; `0` disables it. |
| `barHeight` / `barHeightDp` | `62.dp` | Bar height; font-scale compensation is added on top. |
| `edgeMargin` / `edgeMarginDp` | `21.dp` | Horizontal margin and minimum bottom margin; the system navigation inset wins if larger. |
| `cornerRadius` / `cornerRadiusDp` | `1000.dp` | Superellipse radius, clamped to half the shortest side. The lens uses a concentric inner radius: this value minus the 4.dp inset. |
| `iconSize` / `iconSizeDp` | `28.dp` | Side length of the square icon box. |
| `labelSize` / `labelSizeSp` | `10.sp` | Font size of the labels. |
| `accentColor` | `null` | Selected icon tint; `null` uses the Compose theme primary or the native theme accent. |
| `iconColor` | `null` | Unselected icon tint; `null` uses `onSurfaceVariant` in Compose or the native secondary text color. Ignored when a destination sets `tinted = false`. |
| `labelColor` | `null` | Unselected label color; `null` uses the same secondary color as icons. |
| `selectedLabelColor` | `null` | Selected label color; `null` uses the accent color. |
| `showLabels` | `true` | Draw destination labels. |
| `showIcons` | `true` | Draw destination icons. |
| `lensMagnify` | `0.16f` | Scale amount of the selected item inside the lens. |
| `pressGrowth` / `pressGrowthDp` | `16.dp` | How much the bar grows while pressed. |
| `jellyStrength` | `1f` | Lens stretch and rebound multiplier while dragging. |
| `flingProjectionMs` | `100` | Velocity projection window for the release target. |
| `entryDurationMs` | `300` | Entry animation duration. |
| `exitDurationMs` | `300` | Exit animation duration. |
| `haptics` | `true` | Haptic tick when the selection changes. |
| `hoverHighlight` | `true` | Pointer-hover lens snapping and highlight. |

`navigationDockInset(style)` returns the vertical space Compose content should
reserve: bar height plus font-scale compensation plus
`max(edgeMargin, system bottom inset)`. The native View exposes the same value
as `getDockInsetPx()`.
