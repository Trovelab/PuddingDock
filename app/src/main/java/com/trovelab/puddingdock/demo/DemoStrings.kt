package com.trovelab.puddingdock.demo

import androidx.compose.runtime.staticCompositionLocalOf

/** Language setting for the demo app; follows the system by default. */
enum class LanguageMode(val storageKey: String?) {
    System(null),
    Chinese("zh"),
    English("en");

    companion object {
        fun fromStorage(key: String?): LanguageMode =
            entries.firstOrNull { it.storageKey == key } ?: System
    }
}

/**
 * All copy for the demo. The dock itself contains no strings; labels are
 * supplied by the caller through
 * [com.trovelab.puddingdock.ui.navigation.NavigationDockDestination], so a
 * real app can reuse its own localized resources directly.
 */
interface DemoStrings {
    val languageFollowSystem: String
    val languageChinese: String
    val languageEnglish: String
    val language: String

    val tabAppearance: String
    val tabAnimation: String

    val themeAndVisibility: String
    val darkMode: String
    val showDock: String

    val opacity: String

    val accentDefault: String
    val accentColor: String
    val barColor: String
    val lensColor: String
    val barStrokeWidth: String
    val barStrokeColor: String
    val barStrokeAlpha: String

    val shadow: String
    val barShadowColor: String
    val barShadowAlpha: String
    val barShadowRadius: String
    val barShadowOffsetX: String
    val barShadowOffsetY: String
    val iconColor: String
    val dynamicColor: String
    val labelColor: String
    val selectedLabelColor: String
    val themeDefault: String
    val useAccent: String
    val close: String

    val colorBlue: String
    val colorPurple: String
    val colorRed: String
    val colorOrange: String
    val colorYellow: String
    val colorGreen: String
    val colorBlack: String
    val colorWhite: String

    val navigationContent: String
    val showIcons: String
    val showLabels: String
    val iconCount: String
    val pageFour: String
    val pageFive: String

    val size: String
    val barHeight: String
    val edgeMargin: String
    val iconSize: String
    val labelSize: String

    val cornerRadius: String
    val capsule: String

    val haptics: String
    val hover: String

    val badge: String
    val showBadge: String
    val badgeColor: String

    val feelAndFeedback: String
    val pressGrowth: String
    val jelly: String

    val appearDisappear: String
    val entryDuration: String
    val exitDuration: String

    val effects: String
    val flingProjection: String
    val lensMagnify: String

    val replay: String
    val resetPage: String
}

object ZhStrings : DemoStrings {
    override val languageFollowSystem = "跟随系统"
    override val languageChinese = "中文"
    override val languageEnglish = "English"
    override val language = "语言"

    override val tabAppearance = "外观"
    override val tabAnimation = "动画"

    override val themeAndVisibility = "主题与显示"
    override val darkMode = "深色模式"
    override val showDock = "显示底栏"

    override val opacity = "透明度"

    override val accentDefault = "默认"
    override val accentColor = "强调色"
    override val barColor = "底栏背景色"
    override val lensColor = "选中背景色"
    override val barStrokeWidth = "描边宽度"
    override val barStrokeColor = "描边颜色"
    override val barStrokeAlpha = "描边透明度"

    override val shadow = "底栏阴影"
    override val barShadowColor = "阴影颜色"
    override val barShadowAlpha = "阴影透明度"
    override val barShadowRadius = "模糊半径"
    override val barShadowOffsetX = "水平偏移"
    override val barShadowOffsetY = "垂直偏移"
    override val iconColor = "图标颜色"
    override val dynamicColor = "动态取色"
    override val labelColor = "文字颜色"
    override val selectedLabelColor = "选中文字颜色"
    override val themeDefault = "跟随主题"
    override val useAccent = "跟随强调色"
    override val close = "关闭"

    override val colorBlue = "蓝"
    override val colorPurple = "紫"
    override val colorRed = "红"
    override val colorOrange = "橙"
    override val colorYellow = "黄"
    override val colorGreen = "绿"
    override val colorBlack = "黑"
    override val colorWhite = "白"

    override val navigationContent = "导航内容"
    override val showIcons = "显示图标"
    override val showLabels = "显示文字"
    override val iconCount = "图标数量"
    override val pageFour = "页面 4"
    override val pageFive = "页面 5"

    override val size = "尺寸"
    override val barHeight = "底栏高度"
    override val edgeMargin = "水平边距"
    override val iconSize = "图标大小"
    override val labelSize = "文字大小"

    override val cornerRadius = "圆角半径"
    override val capsule = "胶囊"

    override val haptics = "触感反馈"
    override val hover = "悬停高亮"

    override val badge = "角标"
    override val showBadge = "显示角标"
    override val badgeColor = "角标颜色"

    override val feelAndFeedback = "手感与反馈"
    override val pressGrowth = "按压隆起"
    override val jelly = "果冻强度"

    override val appearDisappear = "出现与消失"
    override val entryDuration = "入场时长"
    override val exitDuration = "退场时长"

    override val effects = "动效"
    override val flingProjection = "甩动投影"
    override val lensMagnify = "透镜放大"

    override val replay = "重播入场动画"
    override val resetPage = "恢复本页默认"
}

object EnStrings : DemoStrings {
    override val languageFollowSystem = "Follow system"
    override val languageChinese = "中文"
    override val languageEnglish = "English"
    override val language = "Language"

    override val tabAppearance = "Appearance"
    override val tabAnimation = "Animation"

    override val themeAndVisibility = "Theme & visibility"
    override val darkMode = "Dark mode"
    override val showDock = "Show navigation bar"

    override val opacity = "Opacity"

    override val accentDefault = "Default"
    override val accentColor = "Accent color"
    override val barColor = "Bar background"
    override val lensColor = "Selected background"
    override val barStrokeWidth = "Stroke width"
    override val barStrokeColor = "Stroke color"
    override val barStrokeAlpha = "Stroke opacity"

    override val shadow = "Bar shadow"
    override val barShadowColor = "Shadow color"
    override val barShadowAlpha = "Shadow opacity"
    override val barShadowRadius = "Blur radius"
    override val barShadowOffsetX = "Horizontal offset"
    override val barShadowOffsetY = "Vertical offset"
    override val iconColor = "Icon color"
    override val dynamicColor = "Dynamic color"
    override val labelColor = "Label color"
    override val selectedLabelColor = "Selected label color"
    override val themeDefault = "Theme default"
    override val useAccent = "Use accent"
    override val close = "Close"

    override val colorBlue = "Blue"
    override val colorPurple = "Purple"
    override val colorRed = "Red"
    override val colorOrange = "Orange"
    override val colorYellow = "Yellow"
    override val colorGreen = "Green"
    override val colorBlack = "Black"
    override val colorWhite = "White"

    override val navigationContent = "Navigation content"
    override val showIcons = "Show icons"
    override val showLabels = "Show labels"
    override val iconCount = "Icon count"
    override val pageFour = "Page 4"
    override val pageFive = "Page 5"

    override val size = "Size"
    override val barHeight = "Bar height"
    override val edgeMargin = "Horizontal margin"
    override val iconSize = "Icon size"
    override val labelSize = "Label size"

    override val cornerRadius = "Corner radius"
    override val capsule = "Capsule"

    override val haptics = "Haptics"
    override val hover = "Hover highlight"

    override val badge = "Badge"
    override val showBadge = "Show badges"
    override val badgeColor = "Badge color"

    override val feelAndFeedback = "Feel & feedback"
    override val pressGrowth = "Press growth"
    override val jelly = "Jelly strength"

    override val appearDisappear = "Appear & disappear"
    override val entryDuration = "Enter duration"
    override val exitDuration = "Exit duration"

    override val effects = "Effects"
    override val flingProjection = "Fling projection"
    override val lensMagnify = "Lens magnification"

    override val replay = "Replay entrance"
    override val resetPage = "Reset this page"
}

internal val LocalDemoStrings = staticCompositionLocalOf<DemoStrings> { ZhStrings }
