package com.autocaretracker.data.manual

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.autocaretracker.domain.OwnersManualRecommendationEngine
import com.autocaretracker.domain.ParsedVehicleInfo
import com.autocaretracker.domain.VehicleManualParser
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class OwnersManualImportResult(
    val displayName: String,
    val extractedText: String,
    val parsedVehicleInfo: ParsedVehicleInfo?,
)

class OwnersManualImportService(
    private val context: Context,
) {
    suspend fun importOwnersManual(manualUri: String): OwnersManualImportResult = withContext(Dispatchers.IO) {
        val uri = Uri.parse(manualUri)
        val displayName = queryDisplayName(uri) ?: "Owner's Manual.pdf"
        val relevantBlocks = linkedSetOf<String>()
        val pageTextBlocks = mutableListOf<String>()
        val recognizer = TextRecognition.getClient()
        val parcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IOException("Unable to open the selected PDF.")

        try {
            val renderer = PdfRenderer(parcelFileDescriptor)
            try {
                for (pageIndex in 0 until renderer.pageCount) {
                    val page = renderer.openPage(pageIndex)
                    try {
                        val bitmap = renderPageBitmap(page)
                        val pageText = Tasks.await(
                            recognizer.process(
                                InputImage.fromBitmap(bitmap, 0),
                            ),
                        ).text
                        bitmap.recycle()
                        if (pageText.isNotBlank()) {
                            pageTextBlocks += pageText
                        }
                        OwnersManualRecommendationEngine
                            .filterRelevantText(pageText)
                            .forEach(relevantBlocks::add)
                    } finally {
                        page.close()
                    }
                }
            } finally {
                renderer.close()
            }
        } finally {
            recognizer.close()
            parcelFileDescriptor.close()
        }

        OwnersManualImportResult(
            displayName = displayName,
            extractedText = relevantBlocks.joinToString("\n\n"),
            parsedVehicleInfo = VehicleManualParser.parse(
                displayName = displayName,
                fullText = pageTextBlocks.joinToString("\n\n"),
            ),
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            val columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (columnIndex >= 0 && cursor.moveToFirst()) {
                return cursor.getString(columnIndex)
            }
        }

        return null
    }

    private fun renderPageBitmap(page: PdfRenderer.Page): Bitmap {
        val scale = (1440f / max(page.width, page.height).toFloat()).coerceAtLeast(1f)
        val width = max((page.width * scale).roundToInt(), 1)
        val height = max((page.height * scale).roundToInt(), 1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawColor(Color.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return bitmap
    }
}
