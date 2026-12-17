# PuddingDock

[![JitPack](https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fapi.github.com%2Frepos%2FTrovelab%2FPuddingDock%2Freleases%2Flatest&query=%24.tag_name&label=JitPack&color=blue)](https://jitpack.io/#Trovelab/PuddingDock)
[![Compose Demo APK](https://img.shields.io/badge/Compose%20Demo-APK%20Download-brightgreen?logo=android)](https://github.com/Trovelab/PuddingDock/releases/download/1.0.2/PuddingDock-Compose-Demo-1.0.2.apk)

一个兼具 Material Design 美感与 iOS 动画的底部导航栏。

PuddingDock 是一个可复用的 Android 悬浮底栏库。同一套底栏提供两种用法：

- **Jetpack Compose**：`NavigationDock`。
- **Kotlin/Java + XML**：`NavigationDockView`，一个可以直接写进 XML 的原生
  `android.view.View`。它不依赖 Compose，宿主项目也不需要引入 Compose。

源码与发布：[github.com/Trovelab/PuddingDock](https://github.com/Trovelab/PuddingDock)。

## 展示

<p align="center">
  <img src="docs/demo.gif" width="360" alt="PuddingDock 动画演示" />
  <br />
  <img src="docs/styles.jpg" width="560" alt="PuddingDock 样式示例" />
</p>

## 特性

- 液体玻璃手感：胶囊形超级椭圆、弹簧驱动的液体透镜、按压隆起、
  拖拽、甩动、入场 / 退场动画和触感反馈。
- Compose 和原生 XML/Java 两套 API，渲染的是同一个底栏。
- 用 Compose 的 `DockStyle`、原生 `DockStyle` 与 `DockStyleBuilder`，或
  `app:dock…` XML 属性实时调整外观和手感。
- 图标和文字都由你的应用提供。图标支持 PNG、WebP、VectorDrawable 或任意
  Compose `Painter`；选中状态可以单独换一张图，也可以保留图片原色。库本身
  不内置图标，导航项数量也不受限制。
- 两套实现共享一个纯 Kotlin 核心（`navigation-core`）：弹簧、速度追踪、
  超级椭圆几何和底栏布局都在这里。
- 支持圆点或数字胶囊角标，每个角标都能单独设置颜色；角标会跟着图标一起缩放。
- 每个导航项都有 Tab 语义、选中状态和重复点击回调。
- 支持 Android 9（API 28）及以上。

## 环境要求

- Android 9（API 28）及以上。
- 使用 Compose API 时，项目需要引入 Jetpack Compose。
- 使用 XML / Java API 时，普通 `Activity`、`AppCompatActivity`、`Fragment`
  或其他 View 宿主都可以。不需要 `ComponentActivity`、`ViewTreeLifecycleOwner`，
  也不需要 Compose 依赖。
- 使用 Kotlin 2.2.10 构建；Compose 模块使用 Compose BOM 2026.02.01。
  `compileSdk = 37`，`minSdk = 28`。

### 模块

- `navigation-core`：纯 Kotlin 算法，包括弹簧模拟、Flutter 速度追踪、
  超级椭圆路径和底栏布局，不依赖 Android 或 Compose。
- `navigation`：Jetpack Compose 界面（`NavigationDock`），依赖 Compose
  Runtime、UI、Foundation、Material 3 和 `navigation-core`。
- `navigation-view`：原生 `NavigationDockView`，依赖 AndroidX Core、
  CustomView 和 `navigation-core`，不依赖 Compose。

两套 API 可以单独使用，也可以同时出现在一个应用里。`navigation-view` 不会
连带引入 Compose 实现。

## 安装

PuddingDock 已发布到 JitPack。当前版本是 `1.0.2`；后续版本使用对应的
Git tag。已发布的产物见
[JitPack 页面](https://jitpack.io/#Trovelab/PuddingDock/1.0.2)。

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
    // 原生 XML / Java API（不依赖 Compose）
    // implementation("com.github.Trovelab.PuddingDock:navigation-view:1.0.2")
}
```

`navigation-core` 会由两套 API 作为传递依赖自动引入，不需要单独声明。

## Compose API

Compose 相关类型都在 `com.trovelab.puddingdock.ui.navigation` 包下。

把底栏放在 `Box` 的底部，再用 `navigationDockInset` 给页面内容留出空间：

```kotlin
@Composable
fun HomeScreen() {
    var selected by rememberSaveable { mutableStateOf(0) }
    val destinations = remember {
        listOf(
            NavigationDockDestination(Icons.Outlined.Home, "首页"),
            NavigationDockDestination(Icons.Outlined.Search, "搜索"),
            NavigationDockDestination(Icons.Outlined.Settings, "设置"),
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

- `selectedIndex` 由外部状态控制，底栏会自动把它限制在合法范围内。
- 点击导航项，或者拖拽松手后选中项发生变化时，会回调 `onSelected`。
- 再次点击当前已经选中的导航项时，会回调 `onReselected`；拖拽结束在原来的
  项上不会触发。
- `visible = false` 会播放退场动画，并移除触摸区域。
- 底栏会占满可用宽度，并在底部居中绘制一条有最大宽度限制的胶囊。请把它放在
  `Alignment.BottomCenter`。
- 每个导航项都会作为带标签、选中状态和点击动作的 Tab 暴露给无障碍服务。

PNG、WebP 或其他 Compose `Painter`，用 `NavigationDockPainterDestination`
列表传给同一个 `NavigationDock`：

```kotlin
val destinations = listOf(
    NavigationDockPainterDestination(
        painter = painterResource(R.drawable.ic_home),
        label = "首页",
    ),
    NavigationDockPainterDestination(
        painter = painterResource(R.drawable.ic_search),
        label = "搜索",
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

`selectedPainter` 只在导航项进入透镜时显示。默认情况下，图标会按底栏的
普通图标色或选中色着色；设置 `tinted = false` 后会保留图片原本的颜色
（文字仍然使用选中色）。

## Kotlin/Java + XML API

View 相关类型都在 `com.trovelab.puddingdock.navigation.view` 包下。

`NavigationDockView` 是一个可以直接写进 XML 的原生 `View`，用 `Canvas`、
`Path` 和 `MotionEvent` 绘制。它和 Compose API 共用同一套弹簧、布局和
超级椭圆算法，但宿主不需要 Compose、Compose 编译器，也不需要
`ComponentActivity`。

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

`dockLabels` 和 `dockIcons` 是可选的数组，两项一一对应；图标可以是 PNG、
WebP 或 VectorDrawable。`dockSelectedIcons` 是另一个可选数组，用来指定选中
状态的图标；某一项缺失或为 `0` 时，会回退到 `dockIcons`。如果你在 Kotlin
或 Java 里设置导航项，可以完全省略这些数组。XML 数组里的图标始终走着色模式；
需要保留原图颜色时，请在代码里传 `DockItem(..., tinted = false)`。

```java
NavigationDockView dock = findViewById(R.id.navigation_dock);

// 以 XML 里的样式为基础，只修改这里设置的项目。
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

`DockStyleBuilder` 是原生 `DockStyle` 的 Java 友好 Builder：尺寸用 dp 的
`float`，标签字号用 sp，颜色直接传 Android 颜色整数。`DockStyle` 的每个
字段都有对应的 Builder 方法；构造函数可以额外传入一个已有样式，未设置的
字段会保持不变。想恢复主题推导出来的颜色时，调用 `clearBarColor()`、
`clearLensColor()`、`clearBarStrokeColor()`、`clearBarShadowColor()`、
`clearAccentColor()`、`clearLabelColor()`、`clearSelectedLabelColor()` 或
`clearIconColor()`。

`DockItem.Builder` 只是可选的写法，原来的 `DockItem` 构造函数仍然可以使用。

### View API

- `setDestinations(vararg DockItem)` 或 `setDestinations(List<DockItem>)`。
- `getDestinations()` 返回当前的导航项列表。
- `DockItem.selectedIconRes` 指定选中状态图标；传 `0` 时继续使用 `iconRes`。
- `DockItem.tinted` 默认为 `true`。设为 `false` 后，PNG/WebP 在两种状态下
  都会保留原色；`DockItem.Builder` 也提供同样的选项。
- `selectedIndex`、`dockVisible`、`dockStyle`、`dynamicColor` 都有对应的 Java
  getter/setter；`selectedIndex`、`dockVisible`、`dynamicColor` 还可以通过
  `app:dockSelectedIndex`、`app:dockVisible`、`app:dockDynamicColor` 在 XML 里设置。
  通过代码修改 `selectedIndex` 不会触发选中回调。
- `setOnDestinationSelectedListener` 和
  `setOnDestinationReselectedListener` 是可选的 SAM 回调。
- `getDockInsetPx()` 返回页面底部需要留出的空间（px），算法与
  `navigationDockInset` 相同。请在 View attach 之后再调用。
- 选中索引和显示状态会自动保存在 View 的实例状态里。
- `DockStyle` 的每个字段都有对应的 `app:dock…` XML 属性和
  `DockStyleBuilder` 方法，完整属性列表见
  [`attrs.xml`](navigation-view/src/main/res/values/attrs.xml)。

原生 View 会根据宿主主题解析浅色 / 深色颜色：`android:colorAccent`、
`android:colorBackgroundFloating` 以及主次文字颜色。`dockBarColor` 和
`dockLensColor` 分别覆盖底栏和透镜背景色，`dockBarStrokeColor` 覆盖默认的
主题轮廓描边色，`dockBarStrokeAlpha` 再乘上描边透明度；`dockBarShadowColor`
覆盖默认黑色阴影，`dockBarShadowAlpha` 再乘上阴影透明度，阴影在深色主题下
默认更重；`dockAccentColor` 覆盖选中图标颜色；未设置这些颜色时，
`dockDynamicColor="true"` 会改用 Android 12+
的系统壁纸配色。不需要宿主使用 Material 3 主题。

## 导航项与角标

Compose 里的导航项可以用 `ImageVector`，也可以通过
`NavigationDockPainterDestination` 传入 `Painter`；XML/Java 则使用 PNG、WebP
或 VectorDrawable 资源。Painter 导航项和 `DockItem` 都支持单独的选中状态图标
（`selectedPainter` / `selectedIconRes`），只在导航项进入透镜时显示。

默认情况下，图标只取形状，颜色由底栏统一决定，所以 PNG/WebP 最好使用透明
背景的单色图形。如果想让图片保留原本的颜色，可以在 Painter 导航项或
`DockItem` 上设置 `tinted = false`，此时只有文字还会使用选中色。XML 数组始终
使用着色模式。

```kotlin
NavigationDockDestination(
    icon = Icons.Outlined.Home,
    label = "首页",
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

- `badge = null`：不显示角标。
- `count = null`：显示一个圆点。
- 填入数字：显示数字胶囊；超过 99 显示为 `99+`。
- 每个角标都可以单独设置颜色。
- 标签就是普通字符串，由你的应用提供，可以来自本地化资源。
- Compose 项目可以添加 `androidx.compose.material:material-icons-extended`
  来使用 Material Icons，也可以传入任意 `ImageVector` 或 `Painter`。

## `DockStyle`

所有默认值都采用默认外观参数。Compose API 使用 `Dp`、`TextUnit` 和
`Color`；原生 API 使用 `barHeightDp`、`edgeMarginDp`、`cornerRadiusDp`、
`iconSizeDp`、`pressGrowthDp`、`labelSizeSp`、`barStrokeWidthDp`、
`barShadowRadiusDp`、`barShadowOffsetXDp`、`barShadowOffsetYDp`，尺寸是
`Float` 的 dp/sp 值，颜色是 Android 颜色整数。其余参数名两套 API 相同。

| 参数 | 默认值 | 说明 |
| --- | --- | --- |
| `opacity` | `1f` | 底栏和透镜表面的不透明度。 |
| `barColor` | `null` | 底栏背景色；`null` 时使用主题表面色。 |
| `lensColor` | `null` | 选中透镜（选中项背景）的颜色；`null` 时使用主题表面色。 |
| `barStrokeWidth` / `barStrokeWidthDp` | `0.dp` | 底栏描边宽度；`0` 表示不绘制。描边以底栏边缘为中心，并跟随底栏一起缩放。 |
| `barStrokeColor` | `null` | 底栏描边颜色；`null` 时使用淡化的主题轮廓色（Compose 用 `outline`，原生 View 用次要文字颜色）。 |
| `barStrokeAlpha` | `1f` | 描边的不透明度倍率（0–1），叠加在描边颜色自身的 alpha 上，不受表面 `opacity` 影响。 |
| `barShadowRadius` / `barShadowRadiusDp` | `24.dp` | 底栏投影的模糊半径；`0` 表示不绘制阴影。贴合的接触阴影层会随这个值一起缩放。 |
| `barShadowOffsetX` / `barShadowOffsetXDp` | `0.dp` | 底栏投影的水平偏移。 |
| `barShadowOffsetY` / `barShadowOffsetYDp` | `8.dp` | 底栏投影的垂直偏移。 |
| `barShadowColor` | `null` | 底栏投影颜色；`null` 时使用黑色。深色主题下默认阴影响应更重。 |
| `barShadowAlpha` | `1f` | 阴影的不透明度倍率（0–1），叠加在阴影颜色自身的 alpha 上；`0` 表示关闭阴影。 |
| `barHeight` / `barHeightDp` | `62.dp` | 底栏高度；实际渲染时还会加上字体缩放带来的额外高度。 |
| `edgeMargin` / `edgeMarginDp` | `21.dp` | 左右边距，也是最小底部边距；系统导航栏 inset 更大时以 inset 为准。 |
| `cornerRadius` / `cornerRadiusDp` | `1000.dp` | 超级椭圆的圆角，最大不超过最短边的一半；透镜使用同心内圆角，即这个值减去 4dp 内边距。 |
| `iconSize` / `iconSizeDp` | `28.dp` | 图标所在方形区域的边长。 |
| `labelSize` / `labelSizeSp` | `10.sp` | 标签字号。 |
| `accentColor` | `null` | 选中图标的着色；`null` 时使用 Compose 主题的 primary 或原生主题的 accent。 |
| `iconColor` | `null` | 未选中图标的着色；`null` 时使用 Compose 的 `onSurfaceVariant` 或原生主题的次要文字颜色。导航项设置 `tinted = false` 时不起作用。 |
| `labelColor` | `null` | 未选中标签颜色；`null` 时使用和未选中图标相同的次要颜色。 |
| `selectedLabelColor` | `null` | 选中标签颜色；`null` 时使用强调色。 |
| `showLabels` | `true` | 是否绘制标签。 |
| `showIcons` | `true` | 是否绘制图标。 |
| `lensMagnify` | `0.16f` | 选中项在透镜里的放大比例。 |
| `pressGrowth` / `pressGrowthDp` | `16.dp` | 按下时整条底栏的隆起幅度。 |
| `jellyStrength` | `1f` | 拖拽时透镜的拉伸和回弹倍率。 |
| `flingProjectionMs` | `100` | 松手甩动时，按速度预测落点的时间长度。 |
| `entryDurationMs` | `300` | 入场动画时长。 |
| `exitDurationMs` | `300` | 退场动画时长。 |
| `haptics` | `true` | 选中项变化时是否触发触感反馈。 |
| `hoverHighlight` | `true` | 鼠标悬停时，透镜是否吸附并高亮。 |

`navigationDockInset(style)` 返回 Compose 页面内容应该预留的底部空间：底栏高度
+ 字体缩放补偿 + `max(edgeMargin, 系统底部 inset)`。原生 View 用
`getDockInsetPx()` 返回同样的值。
