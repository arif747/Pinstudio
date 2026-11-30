package com.example.data

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.provider.MediaStore
import android.util.LruCache
import androidx.core.content.FileProvider
import com.example.model.GlobalBorderConfig
import com.example.model.PinPage
import com.example.render.PinRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class PinBitmapCache {
    private val cache = object : LruCache<String, Bitmap>(24) {
        override fun entryRemoved(evicted: Boolean, key: String?, oldValue: Bitmap?, newValue: Bitmap?) {
            // Let GC reclaim evicted bitmaps naturally
        }
    }

    fun get(path: String): Bitmap? {
        val cached = cache.get(path)
        if (cached != null && !cached.isRecycled) return cached
        val file = File(path)
        if (!file.exists()) return null
        val decoded = BitmapFactory.decodeFile(path) ?: return null
        cache.put(path, decoded)
        return decoded
    }

    fun put(path: String, bitmap: Bitmap) {
        cache.put(path, bitmap)
    }
}

object PinMediaHelper {

    private const val MAX_IMAGE_DIM = 1600
    // 200 DPI A4: 210mm / 25.4 * 200 = 1654, 297mm / 25.4 * 200 = 2339
    private const val EXPORT_A4_WIDTH_PX = 1654
    private const val EXPORT_A4_HEIGHT_PX = 2339

    suspend fun copyPickedImageToInternal(
        context: Context,
        sourceUri: Uri,
        bitmapCache: PinBitmapCache
    ): String? = withContext(Dispatchers.IO) {
        try {
            val imagesDir = File(context.filesDir, "pin_images").apply { mkdirs() }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }

            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sampleSize > MAX_IMAGE_DIM) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val rotationDegrees = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f

            val finalBitmap = if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
                    if (it != rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            val outFile = File(imagesDir, "pin_${UUID.randomUUID()}.png")
            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            bitmapCache.put(outFile.absolutePath, finalBitmap)
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun exportPageToPng(
        context: Context,
        page: PinPage,
        pageNumber: Int,
        borderConfig: GlobalBorderConfig,
        bitmapCache: PinBitmapCache
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val bitmap = Bitmap.createBitmap(
                EXPORT_A4_WIDTH_PX,
                EXPORT_A4_HEIGHT_PX,
                Bitmap.Config.ARGB_8888
            )
            val canvas = android.graphics.Canvas(bitmap)
            val renderer = PinRenderer(context)
            renderer.drawA4Sheet(
                canvas = canvas,
                sheetWidthPx = EXPORT_A4_WIDTH_PX.toFloat(),
                sheetHeightPx = EXPORT_A4_HEIGHT_PX.toFloat(),
                pins = page.pins,
                borderConfig = borderConfig,
                selectedPinId = null,
                bitmapProvider = { path -> bitmapCache.get(path) },
                showPlaceholders = false,
                showSelectionHighlight = false,
                hideGuidesOnEmptyPins = true
            )

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "PinStudio_Hal${pageNumber}_$timestamp.png"

            // Also save a copy in cache/exports for instant FileProvider sharing
            val shareDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val shareFile = File(shareDir, fileName)
            FileOutputStream(shareFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PinStudio")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val mediaUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (mediaUri != null) {
                    resolver.openOutputStream(mediaUri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(mediaUri, values, null, null)
                }
            } else {
                val appPicsDir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "PinStudio").apply { mkdirs() }
                val outFile = File(appPicsDir, fileName)
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
            }

            bitmap.recycle()
            val providerUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                shareFile
            )
            Result.success(providerUri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareImageUri(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Desain Pin A4"))
    }

    fun printPages(
        activity: Activity,
        pages: List<PinPage>,
        borderConfig: GlobalBorderConfig,
        bitmapCache: PinBitmapCache
    ) {
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "Pin Studio - Cetak A4"
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        val adapter = object : PrintDocumentAdapter() {
            private var pdfDocument: PrintedPdfDocument? = null
            private var printAttrs: PrintAttributes = attributes

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                printAttrs = newAttributes
                pdfDocument = PrintedPdfDocument(activity, newAttributes)
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("PinStudio_A4.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(pages.size)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pageRanges: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = pdfDocument ?: run {
                    callback.onWriteFailed("PDF document not initialized")
                    return
                }
                val renderer = PinRenderer(activity)
                try {
                    pages.forEachIndexed { index, pinPage ->
                        if (cancellationSignal?.isCanceled == true) {
                            callback.onWriteCancelled()
                            return
                        }
                        val pdfPage = doc.startPage(index)
                        val pageCanvas = pdfPage.canvas
                        renderer.drawA4Sheet(
                            canvas = pageCanvas,
                            sheetWidthPx = pageCanvas.width.toFloat(),
                            sheetHeightPx = pageCanvas.height.toFloat(),
                            pins = pinPage.pins,
                            borderConfig = borderConfig,
                            selectedPinId = null,
                            bitmapProvider = { path -> bitmapCache.get(path) },
                            showPlaceholders = false,
                            showSelectionHighlight = false,
                            hideGuidesOnEmptyPins = true
                        )
                        doc.finishPage(pdfPage)
                    }
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                    pdfDocument = null
                }
            }

            override fun onFinish() {
                pdfDocument?.close()
                pdfDocument = null
            }
        }

        printManager.print(jobName, adapter, attributes)
    }
}
