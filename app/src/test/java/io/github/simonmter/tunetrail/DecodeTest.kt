package io.github.simonmter.tunetrail

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import org.junit.Assert.assertEquals
import org.junit.Test

class DecodeTest {
    private val link = "https://www.hitstergame.com/de/00002"

    /** Draws the code like a camera plane, with padding bytes after each row. */
    private fun roundTrip(dark: Int, light: Int): String? {
        val size = 300
        val stride = size + 20
        val matrix = QRCodeWriter().encode(link, BarcodeFormat.QR_CODE, size, size)
        val plane = ByteArray(stride * size)
        for (y in 0 until size) for (x in 0 until size) {
            plane[y * stride + x] = (if (matrix[x, y]) dark else light).toByte()
        }
        return decodeQr(plane, stride, size, size)
    }

    @Test fun readsDarkOnLight() = assertEquals(link, roundTrip(dark = 20, light = 230))

    @Test fun readsLightOnDark() = assertEquals(link, roundTrip(dark = 230, light = 20))
}
