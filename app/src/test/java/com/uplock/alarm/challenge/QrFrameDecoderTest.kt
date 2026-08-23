package com.uplock.alarm.challenge

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QrFrameDecoderTest {
    @Test
    fun `generated QR luminance decodes to exact credential`() {
        val credential = "uplock:73a778c4-c57c-4fb7-bf02-b957217fd9dd"
        val size = 320
        val matrix = QRCodeWriter().encode(credential, BarcodeFormat.QR_CODE, size, size)
        val luminance = ByteArray(size * size) { index ->
            val x = index % size
            val y = index / size
            if (matrix[x, y]) 0 else 0xFF.toByte()
        }

        assertEquals(credential, QrFrameDecoder().decode(luminance, size, size))
    }

    @Test
    fun `blank frame does not produce a credential`() {
        val size = 240

        assertNull(QrFrameDecoder().decode(ByteArray(size * size) { 0xFF.toByte() }, size, size))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `invalid luminance dimensions are rejected`() {
        QrFrameDecoder().decode(ByteArray(10), 4, 4)
    }
}
