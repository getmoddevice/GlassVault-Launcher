package com.getmoddevice.glassvaultlauncher.ui.components

import com.getmoddevice.glassvaultlauncher.R

/**
 * Original high-resolution wallpapers bundled inside GlassVault Launcher.
 *
 * All assets are locally generated, royalty-free WebP images stored under
 * `res/drawable-nodpi/` so they work 100% offline with zero network calls.
 */
data class BuiltInWallpaper(
    val id: String,
    val titleResId: Int,
    val drawableResId: Int
) {
    val uriString: String
        get() = "${BuiltInWallpapers.BUILTIN_SCHEME}$id"
}

enum class WallpaperApplyTarget {
    HOME,
    LOCK,
    BOTH
}

object BuiltInWallpapers {
    const val BUILTIN_SCHEME = "builtin://"

    val all: List<BuiltInWallpaper> = listOf(
        BuiltInWallpaper(
            id = "aurora_glass",
            titleResId = R.string.wallpaper_aurora_glass,
            drawableResId = R.drawable.wallpaper_aurora_glass
        ),
        BuiltInWallpaper(
            id = "emerald_prism",
            titleResId = R.string.wallpaper_emerald_prism,
            drawableResId = R.drawable.wallpaper_emerald_prism
        ),
        BuiltInWallpaper(
            id = "sunset_horizon",
            titleResId = R.string.wallpaper_sunset_horizon,
            drawableResId = R.drawable.wallpaper_sunset_horizon
        ),
        BuiltInWallpaper(
            id = "obsidian_silk",
            titleResId = R.string.wallpaper_obsidian_silk,
            drawableResId = R.drawable.wallpaper_obsidian_silk
        ),
        BuiltInWallpaper(
            id = "glacial_frost",
            titleResId = R.string.wallpaper_glacial_frost,
            drawableResId = R.drawable.wallpaper_glacial_frost
        ),
        BuiltInWallpaper(
            id = "violet_nebula",
            titleResId = R.string.wallpaper_violet_nebula,
            drawableResId = R.drawable.wallpaper_violet_nebula
        )
    )

    fun isBuiltIn(uriString: String?): Boolean = uriString?.startsWith(BUILTIN_SCHEME) == true

    fun findByUri(uriString: String?): BuiltInWallpaper? {
        if (uriString.isNullOrBlank() || !uriString.startsWith(BUILTIN_SCHEME)) return null
        val id = uriString.removePrefix(BUILTIN_SCHEME)
        return all.firstOrNull { it.id == id }
    }
}
