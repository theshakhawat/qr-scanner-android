package com.qrscanner.app

import com.qrscanner.app.qr.QrGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class QrGeneratorTest {

    @Test
    fun encodesValidQrMatrixForUtf8() {
        val matrix = QrGenerator.encodeMatrix("https://example.com — বাংলা", 256)
        assertNotNull(matrix)
        assertEquals(256, matrix!!.width)
        assertEquals(256, matrix.height)
    }

    @Test
    fun returnsNullForBlankInput() {
        assertNull(QrGenerator.encodeMatrix("   ", 256))
    }
}
