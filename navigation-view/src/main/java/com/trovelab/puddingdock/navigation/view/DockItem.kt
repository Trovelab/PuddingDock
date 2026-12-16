package com.trovelab.puddingdock.navigation.view

/**
 * A destination in [NavigationDockView].
 *
 * [iconRes] can reference a PNG, WebP, or VectorDrawable; the View loads it
 * through Android's drawable resources. The `dockIcons` array in XML layouts
 * follows the same rule.
 *
 * [selectedIconRes] is optional and used for the selected state (while the
 * dock lens is on that item). Passing 0 falls back to [iconRes]. The
 * `dockSelectedIcons` array in XML layouts provides the same capability.
 *
 * When [tinted] is `true` the icon is tinted with the dock colors; set it to
 * `false` to keep the original PNG/WebP colors.
 */
data class DockItem @JvmOverloads constructor(
    val iconRes: Int,
    val label: String,
    val badge: DockItemBadge? = null,
    val selectedIconRes: Int = 0,
    val tinted: Boolean = true,
) {
    /**
     * Java-friendly builder for [DockItem]. It keeps optional fields readable
     * when only one of them is needed:
     *
     * ```java
     * new DockItem.Builder(R.drawable.ic_home, getString(R.string.home))
     *         .badge(new DockItemBadge(12))
     *         .build();
     * ```
     */
    class Builder(
        private val iconRes: Int,
        private val label: String,
    ) {
        private var badgeValue: DockItemBadge? = null
        private var selectedIconResValue: Int = 0
        private var tintedValue: Boolean = true

        /** Sets the badge; pass `null` to hide it. */
        fun badge(badge: DockItemBadge?) = apply { badgeValue = badge }

        /** Selected-state drawable resource; `0` reuses [iconRes]. */
        fun selectedIconRes(resId: Int) = apply { selectedIconResValue = resId }

        /** Whether to tint the icon with the dock colors. */
        fun tinted(value: Boolean) = apply { tintedValue = value }

        /** Creates the configured [DockItem]. */
        fun build(): DockItem = DockItem(
            iconRes = iconRes,
            label = label,
            badge = badgeValue,
            selectedIconRes = selectedIconResValue,
            tinted = tintedValue,
        )
    }
}

/**
 * Badge configuration. When [count] is `null` a plain dot is drawn; otherwise
 * a numeric pill is drawn.
 *
 * Colors use Android's `@ColorInt`, so Java/XML callers can pass resource
 * colors directly.
 */
data class DockItemBadge @JvmOverloads constructor(
    val count: Int? = null,
    val color: Int = DEFAULT_COLOR,
) {
    companion object {
        /** Same red as the Compose `DockBadge.DefaultColor`. */
        @JvmField
        val DEFAULT_COLOR: Int = 0xFFE53935.toInt()
    }
}
