package com.qrscanner.app.qr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

data class ScanDetection(
    val rawValue: String,
    val formatLabel: String
)

object BarcodeFormatLabels {
    fun fromMlKit(format: Int): String = when (format) {
        Barcode.FORMAT_QR_CODE -> "QR Code"
        Barcode.FORMAT_AZTEC -> "Aztec"
        Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
        Barcode.FORMAT_PDF417 -> "PDF417"
        Barcode.FORMAT_EAN_13 -> "EAN-13"
        Barcode.FORMAT_EAN_8 -> "EAN-8"
        Barcode.FORMAT_UPC_A -> "UPC-A"
        Barcode.FORMAT_UPC_E -> "UPC-E"
        Barcode.FORMAT_CODE_128 -> "Code 128"
        Barcode.FORMAT_CODE_39 -> "Code 39"
        Barcode.FORMAT_CODE_93 -> "Code 93"
        Barcode.FORMAT_CODABAR -> "Codabar"
        Barcode.FORMAT_ITF -> "ITF"
        else -> "Barcode"
    }
}

object GalleryScanner {
    fun scanUri(
        context: Context,
        uri: Uri,
        onResult: (ScanDetection?) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val image = InputImage.fromFilePath(context, uri)
            val scanner = BarcodeScanning.getClient()
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val found = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                    if (found != null) {
                        onResult(
                            ScanDetection(
                                rawValue = found.rawValue.orEmpty(),
                                formatLabel = BarcodeFormatLabels.fromMlKit(found.format)
                            )
                        )
                    } else {
                        onResult(null)
                    }
                    scanner.close()
                }
                .addOnFailureListener { err ->
                    onError(err.localizedMessage ?: "Failed to scan image")
                    scanner.close()
                }
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Unable to read image")
        }
    }
}
