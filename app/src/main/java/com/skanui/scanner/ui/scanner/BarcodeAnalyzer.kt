package com.skanui.scanner.ui.scanner

import android.content.Context
import android.net.Uri
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

fun scannerOptions(): BarcodeScannerOptions =
    BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
        .build()

/**
 * Аналізує кадри з камери через ML Kit. Результати приходять у головний потік.
 */
class BarcodeAnalyzer(
    private val isEnabled: () -> Boolean,
    private val onCode: (raw: String, format: Int) -> Unit,
) : ImageAnalysis.Analyzer {

    private val scanner = BarcodeScanning.getClient(scannerOptions())

    @Volatile
    private var closed = false

    @ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (closed || mediaImage == null || !isEnabled()) {
            imageProxy.close()
            return
        }
        val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        try {
            scanner.process(input)
                .addOnSuccessListener { codes ->
                    if (closed || !isEnabled()) return@addOnSuccessListener
                    val code = codes.firstOrNull { !it.rawValue.isNullOrEmpty() } ?: return@addOnSuccessListener
                    onCode(code.rawValue.orEmpty(), code.format)
                }
                .addOnCompleteListener { imageProxy.close() }
        } catch (e: Exception) {
            imageProxy.close()
        }
    }

    fun close() {
        closed = true
        scanner.close()
    }
}

/** Розпізнає код на вибраному з галереї зображенні. */
fun scanImageUri(context: Context, uri: Uri, onResult: (Pair<String, Int>?) -> Unit) {
    val image = try {
        InputImage.fromFilePath(context, uri)
    } catch (e: Exception) {
        onResult(null)
        return
    }
    val scanner = BarcodeScanning.getClient(scannerOptions())
    scanner.process(image)
        .addOnSuccessListener { codes ->
            val code = codes.firstOrNull { !it.rawValue.isNullOrEmpty() }
            onResult(code?.let { it.rawValue.orEmpty() to it.format })
        }
        .addOnFailureListener { onResult(null) }
        .addOnCompleteListener { scanner.close() }
}
