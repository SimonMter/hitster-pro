package io.github.simonmter.tunetrail

import org.json.JSONObject
import kotlin.random.Random

enum class Pattern(val label: String) { NONE("None"), FADE("Fade"), DOTS("Dots"), STRIPES("Stripes"), WAVES("Waves"), GRID("Grid"), STARS("Stars"), CONFETTI("Confetti"), BUBBLES("Bubbles") }
enum class DiscStyle(val label: String) { GROOVES("Grooves"), PLAIN("Plain"), RAYS("Rays"), SPIRAL("Spiral"), CHECKER("Checker"), TARGET("Target"), PETALS("Petals"), BARS("Equaliser"), GALAXY("Galaxy"), PINWHEEL("Pinwheel"), HONEY("Honeycomb") }
enum class Material(val label: String) { DARK("Dark"), TINTED("Tinted"), LIGHT("Light"), GRADIENT("Gradient"), SWEEP("Two-tone"), RAINBOW("Rainbow") }
enum class Shape(val label: String) { CIRCLE("Circle"), RING("Ring"), SQUARE("Square"), TRIANGLE("Triangle"), HEXAGON("Hexagon"), STAR("Star"), BURST("Burst"), HEART("Heart") }
enum class Marker(val label: String) { DOTS("Dots"), NOTES("Notes"), STARS("Stars"), LINES("Lines"), TRIANGLES("Triangles"), HEARTS("Hearts"), SQUARES("Squares") }
enum class Rim(val label: String) { SOLID("Solid"), DOUBLE("Double"), DASHED("Dashed"), BEADS("Beads"), TEETH("Teeth"), NONE("None") }
enum class Centre(val label: String) { WORDS("Words"), SYMBOL("Symbol"), NOTHING("Nothing") }
enum class CardShape(val label: String) { ROUND("Rounded"), SHARP("Sharp"), PILL("Pill"), CUT("Cut corners"), LEAF("Leaf") }

/** Everything about how the app looks. Colours are ARGB. */
data class Look(
    val accent: Long = 0xFFFFB454,
    val second: Long = 0xFF5EE6B0,
    val background: Long = 0xFF0E2A2E,
    val pattern: Pattern = Pattern.NONE,
    val patternStrength: Float = 0.4f,
    val disc: DiscStyle = DiscStyle.GROOVES,
    val material: Material = Material.DARK,
    val detail: Float = 1f, // how many grooves, rays and so on
    val centre: Shape = Shape.CIRCLE,
    val centreSize: Float = 0.38f,
    val centreText: Centre = Centre.WORDS,
    val marker: Marker = Marker.DOTS,
    val markers: Int = 3,
    val markerSize: Float = 1f,
    val rim: Rim = Rim.SOLID,
    val rimWidth: Float = 1f,
    val glow: Float = 0f,
    val discSize: Float = 1f,
    val card: CardShape = CardShape.ROUND,
    val secret: String = "?",
    val grooves: Int = 6,
    val moving: Boolean = false,
    val motion: Float = 1f, // how fast the wallpaper moves
) {
    fun toJson(): String = JSONObject()
        .put("accent", accent).put("second", second).put("background", background)
        .put("pattern", pattern.name).put("patternStrength", patternStrength.toDouble())
        .put("disc", disc.name).put("material", material.name).put("detail", detail.toDouble())
        .put("centre", centre.name).put("centreSize", centreSize.toDouble()).put("centreText", centreText.name)
        .put("marker", marker.name).put("markers", markers).put("markerSize", markerSize.toDouble())
        .put("rim", rim.name).put("rimWidth", rimWidth.toDouble()).put("glow", glow.toDouble())
        .put("discSize", discSize.toDouble()).put("card", card.name).put("secret", secret)
        .put("grooves", grooves).put("moving", moving).put("motion", motion.toDouble())
        .toString()

    companion object {
        /** Asks for the plain character, so that ♥ and friends are not turned into coloured emoji. */
        fun asText(symbol: String) = symbol + "\uFE0E"

        val SECRETS = listOf("?", "♪", "♫", "★", "♥", "✦", "…")

        /** Unknown or missing entries keep their default, so old saves stay usable. */
        fun fromJson(text: String?): Look {
            val d = Look()
            val j = runCatching { JSONObject(text!!) }.getOrNull() ?: return d
            fun number(key: String, default: Float) = j.optDouble(key, default.toDouble()).toFloat()
            fun <T : Enum<T>> pick(key: String, values: Array<T>, default: T) =
                values.firstOrNull { it.name == j.optString(key) } ?: default
            return Look(
                j.optLong("accent", d.accent), j.optLong("second", d.second), j.optLong("background", d.background),
                pick("pattern", Pattern.values(), d.pattern), number("patternStrength", d.patternStrength),
                pick("disc", DiscStyle.values(), d.disc), pick("material", Material.values(), d.material),
                number("detail", d.detail), pick("centre", Shape.values(), d.centre), number("centreSize", d.centreSize),
                pick("centreText", Centre.values(), d.centreText), pick("marker", Marker.values(), d.marker),
                j.optInt("markers", d.markers), number("markerSize", d.markerSize), pick("rim", Rim.values(), d.rim),
                number("rimWidth", d.rimWidth), number("glow", d.glow), number("discSize", d.discSize),
                pick("card", CardShape.values(), d.card), j.optString("secret", d.secret),
                j.optInt("grooves", d.grooves), j.optBoolean("moving", d.moving), number("motion", d.motion),
            )
        }

        val THEMES: List<Pair<String, Look>> = listOf(
            "Tunetrail" to Look(),
            "Neon night" to Look(0xFFFF4FD8, 0xFF38E8FF, 0xFF0B0620, Pattern.GRID, 0.5f, DiscStyle.RAYS, Material.DARK, rim = Rim.DOUBLE, glow = 1f, card = CardShape.CUT),
            "Sunset" to Look(0xFFFFD166, 0xFFEF476F, 0xFF3B1036, Pattern.FADE, 0.8f, DiscStyle.PETALS, Material.GRADIENT, centre = Shape.BURST, marker = Marker.LINES, markers = 8),
            "Deep sea" to Look(0xFF7FE7FF, 0xFF2D6BFF, 0xFF041C32, Pattern.BUBBLES, 0.5f, DiscStyle.SPIRAL, Material.TINTED, rim = Rim.BEADS, glow = 0.5f),
            "Forest" to Look(0xFFC5E86C, 0xFF4CAF7A, 0xFF10261B, Pattern.DOTS, 0.3f, DiscStyle.HONEY, Material.TINTED, centre = Shape.HEXAGON, marker = Marker.TRIANGLES, card = CardShape.LEAF),
            "Candy" to Look(0xFFE8458B, 0xFF4BB8E8, 0xFFFFF1F6, Pattern.CONFETTI, 0.7f, DiscStyle.PINWHEEL, Material.LIGHT, centre = Shape.HEART, marker = Marker.HEARTS, card = CardShape.PILL, secret = "♥"),
            "Paper" to Look(0xFF222222, 0xFF888888, 0xFFF3EEE2, Pattern.STRIPES, 0.15f, DiscStyle.TARGET, Material.LIGHT, rim = Rim.DASHED, card = CardShape.SHARP, secret = "…"),
            "Gold" to Look(0xFFE8C26A, 0xFFFFF0B8, 0xFF000000, Pattern.STARS, 0.4f, DiscStyle.GALAXY, Material.DARK, centre = Shape.STAR, marker = Marker.STARS, rim = Rim.TEETH, secret = "★"),
        )

        fun random(r: Random = Random): Look {
            fun hue() = android.graphics.Color.HSVToColor(floatArrayOf(r.nextFloat() * 360, 0.45f + r.nextFloat() * 0.4f, 1f)).toLong() and 0xFFFFFFFFL
            val back = android.graphics.Color.HSVToColor(floatArrayOf(r.nextFloat() * 360, 0.4f + r.nextFloat() * 0.5f, 0.08f + r.nextFloat() * 0.14f)).toLong() and 0xFFFFFFFFL
            return Look(
                hue(), hue(), back, Pattern.values().random(r), 0.2f + r.nextFloat() * 0.6f,
                DiscStyle.values().random(r), listOf(Material.DARK, Material.TINTED, Material.GRADIENT, Material.SWEEP, Material.RAINBOW).random(r),
                0.6f + r.nextFloat(), Shape.values().random(r), 0.3f + r.nextFloat() * 0.15f, Centre.values().random(r),
                Marker.values().random(r), r.nextInt(9), 0.7f + r.nextFloat() * 0.8f, Rim.values().random(r),
                0.5f + r.nextFloat() * 1.5f, if (r.nextBoolean()) r.nextFloat() else 0f, 1f,
                CardShape.values().random(r), SECRETS.random(r),
                3 + r.nextInt(12), r.nextBoolean(), 0.5f + r.nextFloat(),
            )
        }
    }
}
