package io.github.simonmter.tunetrail

import android.content.Context

enum class YearCheck(val label: String) { OFF("Off"), GUESSED("Unlisted cards"), ALL("All songs") }

enum class Accent(val label: String, val argb: Long) {
    AMBER("Amber", 0xFFFFB454), MINT("Mint", 0xFF5EE6B0), CORAL("Coral", 0xFFFF7A6B),
    SKY("Sky", 0xFF6FC3FF), VIOLET("Violet", 0xFFB79CFF), LIME("Lime", 0xFFD4F25A),
}

enum class Backdrop(val label: String, val background: Long, val panel: Long) {
    TEAL("Teal", 0xFF0E2A2E, 0xFF17414A), MIDNIGHT("Midnight", 0xFF10162B, 0xFF1D2746),
    BLACK("Black", 0xFF000000, 0xFF17171A), PLUM("Plum", 0xFF24102A, 0xFF3A1C44),
}

enum class DiscStyle(val label: String) { GROOVES("Grooves"), PLAIN("Plain"), RAYS("Rays") }

data class Settings(
    val yearCheck: YearCheck = YearCheck.GUESSED,
    val autoPlay: Boolean = true,
    val clipSeconds: Int = 0, // 0 plays the whole song
    val randomStart: Boolean = false,
    val maxSpeed: Float = 20f,
    val turnsForMax: Float = 2f,
    val rewind: Boolean = true,
    val rpm: Int = DEFAULT_RPM,
    val haptics: Boolean = true,
    val scratch: Boolean = true,
    val scratchVolume: Float = 1f,
    val scratchTone: Float = 1f,
    val musicWhileScratching: Float = 0.4f,
    val accent: Accent = Accent.AMBER,
    val backdrop: Backdrop = Backdrop.TEAL,
    val discStyle: DiscStyle = DiscStyle.GROOVES,
    val dots: Int = 3,
    val discLabel: Boolean = true,
    val keepScreenOn: Boolean = true,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private inline fun <reified T : Enum<T>> choice(key: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == prefs.getString(key, null) } ?: default

    fun load(): Settings {
        val d = Settings()
        return Settings(
            choice("yearCheck", d.yearCheck),
            prefs.getBoolean("autoPlay", d.autoPlay),
            prefs.getInt("clipSeconds", d.clipSeconds),
            prefs.getBoolean("randomStart", d.randomStart),
            prefs.getFloat("maxSpeed", d.maxSpeed),
            prefs.getFloat("turnsForMax", d.turnsForMax),
            prefs.getBoolean("rewind", d.rewind),
            prefs.getInt("rpm", d.rpm),
            prefs.getBoolean("haptics", d.haptics),
            prefs.getBoolean("scratch", d.scratch),
            prefs.getFloat("scratchVolume", d.scratchVolume),
            prefs.getFloat("scratchTone", d.scratchTone),
            prefs.getFloat("musicWhileScratching", d.musicWhileScratching),
            choice("accent", d.accent),
            choice("backdrop", d.backdrop),
            choice("discStyle", d.discStyle),
            prefs.getInt("dots", d.dots),
            prefs.getBoolean("discLabel", d.discLabel),
            prefs.getBoolean("keepScreenOn", d.keepScreenOn),
        )
    }

    fun save(s: Settings) = prefs.edit()
        .putString("yearCheck", s.yearCheck.name).putBoolean("autoPlay", s.autoPlay)
        .putInt("clipSeconds", s.clipSeconds).putBoolean("randomStart", s.randomStart)
        .putFloat("maxSpeed", s.maxSpeed).putFloat("turnsForMax", s.turnsForMax)
        .putBoolean("rewind", s.rewind).putInt("rpm", s.rpm).putBoolean("haptics", s.haptics)
        .putBoolean("scratch", s.scratch).putFloat("scratchVolume", s.scratchVolume)
        .putFloat("scratchTone", s.scratchTone).putFloat("musicWhileScratching", s.musicWhileScratching)
        .putString("accent", s.accent.name).putString("backdrop", s.backdrop.name)
        .putString("discStyle", s.discStyle.name).putInt("dots", s.dots)
        .putBoolean("discLabel", s.discLabel).putBoolean("keepScreenOn", s.keepScreenOn)
        .apply()
}
