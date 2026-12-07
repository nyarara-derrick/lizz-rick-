package com.example.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.data.local.ReunionPreferences

enum class AppIconOption(
    val key: String,
    val label: String,
    val subtitle: String,
    val aliasClassName: String
) {
    BUTTERFLY(
        key = ReunionPreferences.ICON_BUTTERFLY,
        label = "Royal Purple Butterfly",
        subtitle = "Default shimmering butterfly emblem",
        aliasClassName = "com.example.LauncherButterfly"
    ),
    HEART(
        key = ReunionPreferences.ICON_HEART,
        label = "Royal Purple Heart",
        subtitle = "Glowing lavender-orchid dual heart",
        aliasClassName = "com.example.LauncherHeart"
    ),
    COUPLE(
        key = ReunionPreferences.ICON_COUPLE,
        label = "Couple Silhouette",
        subtitle = "Rick & Lizz beneath a violet moon",
        aliasClassName = "com.example.LauncherCouple"
    ),
    CUSTOM_PHOTO(
        key = ReunionPreferences.ICON_CUSTOM,
        label = "Custom Photo Slot",
        subtitle = "Ready for your first selfie together",
        aliasClassName = "com.example.LauncherCustomPhoto"
    )
}

object AppIconSwitcher {
    fun applyAppIcon(context: Context, selectedKey: String) {
        val pm = context.packageManager
        val target = AppIconOption.entries.firstOrNull { it.key == selectedKey } ?: AppIconOption.BUTTERFLY

        AppIconOption.entries.forEach { option ->
            val componentName = ComponentName(context.packageName, option.aliasClassName)
            val newState = if (option == target && option != AppIconOption.BUTTERFLY) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            runCatching {
                pm.setComponentEnabledSetting(
                    componentName,
                    newState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
