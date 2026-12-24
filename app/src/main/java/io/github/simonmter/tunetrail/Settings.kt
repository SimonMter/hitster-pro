package io.github.simonmter.tunetrail

import android.content.Context

enum class YearCheck(val label: String) { OFF("Off"), GUESSED("Unlisted cards"), ALL("All songs") }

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
    val look: Look = Look(),
    val matchIcon: Boolean = true,
    val advancedEditor: Boolean = false,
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
            Look.fromJson(prefs.getString("look", null)),
            prefs.getBoolean("matchIcon", d.matchIcon),
            prefs.getBoolean("advancedEditor", d.advancedEditor),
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
        .putString("look", s.look.toJson()).putBoolean("matchIcon", s.matchIcon)
        .putBoolean("advancedEditor", s.advancedEditor)
.putBoolean("keepScreenOn", s.keepScreenOn)
        .apply()

    fun savedLook(slot: Int): Look? = prefs.getString("look$slot", null)?.let(Look::fromJson)

    fun saveLook(slot: Int, look: Look) = prefs.edit().putString("look$slot", look.toJson()).apply()
}
