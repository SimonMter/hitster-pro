package io.github.simonmter.tunetrail

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class ArtTest {
    private fun draw(look: Look) {
        val image = ImageBitmap(400, 400)
        CanvasDrawScope().draw(Density(2f), LayoutDirection.Ltr, Canvas(image), Size(400f, 400f)) {
            drawBackdrop(look)
            drawGlow(look, look.glow)
            drawRecord(look)
        }
    }

    @Test fun everyChoiceDraws() {
        for (it in Pattern.values()) draw(Look(pattern = it))
        for (it in DiscStyle.values()) for (detail in listOf(0.4f, 2f)) draw(Look(disc = it, detail = detail))
        for (it in Material.values()) draw(Look(material = it))
        for (it in Shape.values()) draw(Look(centre = it))
        for (it in Marker.values()) draw(Look(marker = it, markers = 12))
        for (it in Rim.values()) draw(Look(rim = it))
        repeat(100) { draw(Look.random(Random(it))) }
    }

    @Test fun looksSurviveSaving() {
        repeat(50) {
            val look = Look.random(Random(it))
            assertEquals(look.toJson(), Look.fromJson(look.toJson()).toJson())
        }
        assertEquals(Look(), Look.fromJson("not json"))
    }
}
