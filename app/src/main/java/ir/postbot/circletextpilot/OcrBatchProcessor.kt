package ir.postbot.circletextpilot

import android.content.Context
import android.net.Uri
import dev.davidv.translator.TranslatorApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.translator_core.LanguageCode
import uniffi.translator_core.OcrSourceSelection

/**
 * Runs AKS-Labs' bundled PaddleOCR/MNN engine directly on selected images.
 * Images and recognized text stay on the device.
 */
class OcrBatchProcessor(context: Context) {
    private val appContext = context.applicationContext

    suspend fun recognize(uri: Uri): String = withContext(Dispatchers.IO) {
        val app = appContext as? TranslatorApplication
            ?: error("TranslatorApplication در Manifest تنظیم نشده است.")

        val catalog = app.filePathManager.loadCatalog()
            ?: error("کاتالوگ OCR هنوز آماده نیست یا فایل‌های مدل پیدا نشدند.")

        // AKS bundles the Arabic-script PP-OCRv5 recognizer. Its character
        // dictionary includes Persian-specific letters (پ، چ، ژ، گ).
        val arabicScript = catalog.languageByCode("ar")
            ?: error("مدل OCR خط عربی در کاتالوگ AKS پیدا نشد.")

        val bitmap = app.translationCoordinator.correctBitmap(uri)
        try {
            val result = app.translationCoordinator.ocrWordsOnly(
                bitmap = bitmap,
                to = arabicScript,
                sourceSelection = OcrSourceSelection.Specific(LanguageCode("ar"))
            )
            result?.extractedText.orEmpty()
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }
}
