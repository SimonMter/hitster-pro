package io.github.simonmter.tunetrail

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** A built-in launcher icon and the theme colours it stands for. */
data class IconVariant(val key: String, val accent: Long, val background: Long)

/** Android only allows icons that ship with the app, so the closest one to the theme is shown. */
object AppIcon {
    val VARIANTS = listOf(
        IconVariant("tunetrail", 0xFFFFB454, 0xFF0E2A2E),
        IconVariant("neon", 0xFFFF4FD8, 0xFF0B0620),
        IconVariant("sunset", 0xFFFFD166, 0xFF3B1036),
        IconVariant("sea", 0xFF7FE7FF, 0xFF041C32),
        IconVariant("forest", 0xFFC5E86C, 0xFF10261B),
        IconVariant("candy", 0xFFE8458B, 0xFFFFF1F6),
        IconVariant("paper", 0xFF222222, 0xFFF3EEE2),
        IconVariant("gold", 0xFFE8C26A, 0xFF000000),
        IconVariant("coral", 0xFFFF7A6B, 0xFF2B0F12),
        IconVariant("sky", 0xFF6FC3FF, 0xFF10162B),
        IconVariant("violet", 0xFFB79CFF, 0xFF24102A),
        IconVariant("lime", 0xFFD4F25A, 0xFF1C1C22),
    )

    fun nearest(look: Look): IconVariant {
        fun apart(a: Long, b: Long) = listOf(16, 8, 0).sumOf { shift ->
            val d = ((a shr shift) and 255) - ((b shr shift) and 255)
            d * d
        }
        return VARIANTS.minBy { 2 * apart(it.accent, look.accent) + apart(it.background, look.background) }
    }

    fun apply(context: Context, variant: IconVariant) {
        val packages = context.packageManager
        // The wanted one first, so that there is never a moment without a launcher entry.
        for (it in VARIANTS.sortedBy { it.key != variant.key }) {
            val name = ComponentName(context.packageName, "${AppIcon::class.java.packageName}.Icon_${it.key}")
            val state = if (it.key == variant.key) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            if (packages.getComponentEnabledSetting(name) != state) {
                packages.setComponentEnabledSetting(name, state, PackageManager.DONT_KILL_APP)
            }
        }
    }
}
