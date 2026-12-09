package com.digitalsaathi.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/** Offline PDF and photo operations. Files stay on-device unless explicitly exported. */
object AdvancedPdfTools {
    fun load(context: Context, uri: Uri, password: String = ""): PDDocument {
        PDFBoxResourceLoader.init(context)
        val file = File(context.cacheDir, "pdf_${System.nanoTime()}.pdf")
        context.contentResolver.openInputStream(uri).use { input ->
            FileOutputStream(file).use { output -> (input ?: error("PDF file could not be opened")).copyTo(output) }
        }
        return if (password.isBlank()) PDDocument.load(file) else PDDocument.load(file, password)
    }

    fun split(source: PDDocument, pageIndexes: List<Int>, output: File) {
        require(pageIndexes.isNotEmpty()) { "Select at least one page" }
        PDDocument().use { target ->
            pageIndexes.forEach { index ->
                require(index in 0 until source.numberOfPages) { "Invalid page number" }
                target.importPage(source.getPage(index))
            }
            target.save(output)
        }
    }

    fun rotate(source: PDDocument, pageIndexes: List<Int>, degrees: Int, output: File) {
        require(degrees % 90 == 0) { "Rotation must be 90 degree steps" }
        require(pageIndexes.isNotEmpty()) { "Select at least one page" }
        val indexes = pageIndexes.distinct()
        require(indexes.all { it in 0 until source.numberOfPages }) { "Invalid page number" }
        indexes.forEach { index ->
            val page = source.getPage(index)
            page.rotation = (page.rotation + degrees + 360) % 360
        }
        source.save(output)
    }

    fun deletePages(source: PDDocument, pageIndexes: List<Int>, output: File) {
        require(pageIndexes.isNotEmpty()) { "Select at least one page" }
        val indexes = pageIndexes.distinct()
        require(indexes.all { it in 0 until source.numberOfPages }) { "Invalid page number" }
        require(source.numberOfPages - indexes.size >= 1) { "At least one page must remain" }
        indexes.sortedDescending().forEach { source.removePage(it) }
        source.save(output)
    }

    fun addWatermark(source: PDDocument, text: String, output: File) {
        require(text.isNotBlank()) { "Watermark text is required" }
        source.pages.forEachIndexed { index, page ->
            val box = page.mediaBox
            val width = box.width.coerceAtLeast(1f)
            val height = box.height.coerceAtLeast(1f)
            val scale = min(2f, 2200f / maxOf(width, height)).coerceAtLeast(1f)
            val bitmap = Bitmap.createBitmap((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(82, 110, 110, 110)
                textSize = min(bitmap.width, bitmap.height) * 0.075f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.save()
            canvas.rotate(-25f, bitmap.width / 2f, bitmap.height / 2f)
            canvas.drawText(text.take(80), bitmap.width / 2f, bitmap.height / 2f, paint)
            canvas.restore()
            val bytes = java.io.ByteArrayOutputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                stream.toByteArray()
            }
            bitmap.recycle()
            val image = PDImageXObject.createFromByteArray(source, bytes, "watermark_$index")
            PDPageContentStream(source, page, PDPageContentStream.AppendMode.APPEND, true, true).use { stream ->
                stream.drawImage(image, 0f, 0f, width, height)
            }
        }
        source.save(output)
    }

    fun addPageNumbers(source: PDDocument, output: File) {
        val total = source.numberOfPages
        for (i in 0 until total) {
            val page = source.getPage(i)
            PDPageContentStream(source, page, PDPageContentStream.AppendMode.APPEND, true, true).use { stream ->
                stream.setNonStrokingColor(70, 70, 70)
                stream.setFont(PDType1Font.HELVETICA, 9f)
                stream.beginText()
                stream.newLineAtOffset(page.mediaBox.width - 70f, 22f)
                stream.showText("${i + 1} / $total")
                stream.endText()
            }
        }
        source.save(output)
    }

    fun protect(source: PDDocument, password: String, output: File) {
        require(password.length >= 4) { "Password must contain at least 4 characters" }
        val permission = AccessPermission()
        val policy = StandardProtectionPolicy(password, password, permission)
        policy.encryptionKeyLength = 128
        policy.permissions = permission
        source.protect(policy)
        source.save(output)
    }

    /** Rasterizes pages to JPEG; this reduces size but removes selectable/searchable text. */
    fun compressImagesToPdf(context: Context, uri: Uri, quality: Int, output: File) {
        val rendererFile = File(context.cacheDir, "compress_${System.nanoTime()}.pdf")
        context.contentResolver.openInputStream(uri).use { input ->
            FileOutputStream(rendererFile).use { out -> (input ?: error("PDF not found")).copyTo(out) }
        }
        val pfd = android.os.ParcelFileDescriptor.open(rendererFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
        android.graphics.pdf.PdfRenderer(pfd).use { renderer ->
            val result = PdfDocument()
            for (i in 0 until renderer.pageCount) {
                renderer.openPage(i).use { page ->
                    val scale = min(1200f / page.width, 1600f / page.height).coerceAtMost(1.5f)
                    val bitmap = Bitmap.createBitmap((page.width * scale).toInt().coerceAtLeast(1), (page.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                    page.render(bitmap, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                    val pdfPage = result.startPage(PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, i + 1).create())
                    val stream = java.io.ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(35, 95), stream)
                    val compressed = BitmapFactory.decodeByteArray(stream.toByteArray(), 0, stream.size())
                    pdfPage.canvas.drawBitmap(compressed, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                    result.finishPage(pdfPage)
                    compressed.recycle()
                    bitmap.recycle()
                }
            }
            FileOutputStream(output).use { result.writeTo(it) }
            result.close()
        }
        pfd.close()
        rendererFile.delete()
    }


    fun extract(source: PDDocument, pageIndexes: List<Int>, output: File) {
        require(pageIndexes.isNotEmpty()) { "Select at least one page" }
        PDDocument().use { target -> pageIndexes.forEach { index -> require(index in 0 until source.numberOfPages) { "Invalid page number" }; target.importPage(source.getPage(index)) }; target.save(output) }
    }
    fun rearrange(source: PDDocument, pageOrder: List<Int>, output: File) {
        require(pageOrder.size == source.numberOfPages && pageOrder.toSet().size == pageOrder.size && pageOrder.all { it in 0 until source.numberOfPages }) { "Page order must contain every page exactly once" }
        PDDocument().use { target -> pageOrder.forEach { target.importPage(source.getPage(it)) }; target.save(output) }
    }
    fun unlock(source: PDDocument, output: File) { source.setAllSecurityToBeRemoved(true); source.save(output) }
    fun crop(source: PDDocument, pageIndexes: List<Int>, left: Float, bottom: Float, right: Float, top: Float, output: File) {
        require(left >= 0f && bottom >= 0f && right > left && top > bottom) { "Invalid crop rectangle" }
        pageIndexes.distinct().forEach { index -> require(index in 0 until source.numberOfPages) { "Invalid page number" }; val page=source.getPage(index); require(right <= page.mediaBox.width && top <= page.mediaBox.height) { "Crop area exceeds page bounds" }; page.cropBox=com.tom_roush.pdfbox.pdmodel.common.PDRectangle(left,bottom,right-left,top-bottom) }
        source.save(output)
    }
    fun compressPhotoToTarget(source: Bitmap, targetBytes: Long, output: File): Long {
        require(targetBytes >= 10_000L) { "Target size must be at least 10 KB" }
        var working=source; var owned=false
        try { var quality=92; repeat(18) { FileOutputStream(output).use { working.compress(Bitmap.CompressFormat.JPEG,quality,it) }; if(output.length()<=targetBytes) return output.length(); if(quality>38) quality-=8 else { val smaller=Bitmap.createScaledBitmap(working,(working.width*.88f).toInt().coerceAtLeast(1),(working.height*.88f).toInt().coerceAtLeast(1),true); if(owned) working.recycle(); working=smaller; owned=true; quality=78 } }; return output.length() } finally { if(owned) working.recycle() }
    }

    fun transformPhoto(source: Bitmap, rotation: Float, brightness: Float, contrast: Float, maxWidth: Int, maxHeight: Int, keepRatio: Boolean = true): Bitmap {
        require(maxWidth in 1..10000 && maxHeight in 1..10000) { "Invalid output dimensions" }
        val matrix = android.graphics.Matrix().apply { postRotate(rotation) }
        val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        val scale = min(maxWidth.toFloat() / rotated.width, maxHeight.toFloat() / rotated.height)
        val w = if (keepRatio) (rotated.width * scale).toInt().coerceAtLeast(1) else maxWidth
        val h = if (keepRatio) (rotated.height * scale).toInt().coerceAtLeast(1) else maxHeight
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val c = contrast.coerceIn(0.5f, 2f)
        val b = brightness.coerceIn(-100f, 100f)
        paint.colorFilter = android.graphics.ColorMatrixColorFilter(floatArrayOf(
            c,0f,0f,0f,b, 0f,c,0f,0f,b, 0f,0f,c,0f,b, 0f,0f,0f,1f,0f
        ))
        Canvas(output).drawBitmap(rotated, null, Rect(0, 0, w, h), paint)
        if (rotated !== source) rotated.recycle()
        return output
    }

    /** Fast two-pass box blur. Works offline and avoids allocating full-size temporary bitmaps. */
    fun blurPhoto(source: Bitmap, radius: Int = 16): Bitmap {
        val r = radius.coerceIn(1, 40)
        val width = source.width
        val height = source.height
        val input = IntArray(width * height)
        source.getPixels(input, 0, width, 0, 0, width, height)
        val temp = IntArray(input.size)
        val output = IntArray(input.size)
        val window = r * 2 + 1
        for (y in 0 until height) {
            var red = 0L; var green = 0L; var blue = 0L
            for (k in -r..r) {
                val c = input[y * width + k.coerceIn(0, width - 1)]
                red += Color.red(c); green += Color.green(c); blue += Color.blue(c)
            }
            for (x in 0 until width) {
                temp[y * width + x] = Color.rgb((red / window).toInt(), (green / window).toInt(), (blue / window).toInt())
                val remove = input[y * width + (x - r).coerceIn(0, width - 1)]
                val add = input[y * width + (x + r + 1).coerceIn(0, width - 1)]
                red += Color.red(add) - Color.red(remove)
                green += Color.green(add) - Color.green(remove)
                blue += Color.blue(add) - Color.blue(remove)
            }
        }
        for (x in 0 until width) {
            var red = 0L; var green = 0L; var blue = 0L
            for (k in -r..r) {
                val c = temp[k.coerceIn(0, height - 1) * width + x]
                red += Color.red(c); green += Color.green(c); blue += Color.blue(c)
            }
            for (y in 0 until height) {
                output[y * width + x] = Color.rgb((red / window).toInt(), (green / window).toInt(), (blue / window).toInt())
                val remove = temp[(y - r).coerceIn(0, height - 1) * width + x]
                val add = temp[(y + r + 1).coerceIn(0, height - 1) * width + x]
                red += Color.red(add) - Color.red(remove)
                green += Color.green(add) - Color.green(remove)
                blue += Color.blue(add) - Color.blue(remove)
            }
        }
        return Bitmap.createBitmap(output, width, height, Bitmap.Config.ARGB_8888)
    }

    /** Crop a consistent percentage from each page using that page's own dimensions. */
    fun cropMargins(source: PDDocument, fraction: Float, output: File) {
        require(fraction in 0f..0.45f) { "Crop margin must be between 0% and 45%" }
        source.pages.forEach { page ->
            val box = page.mediaBox
            val dx = box.width * fraction
            val dy = box.height * fraction
            page.cropBox = com.tom_roush.pdfbox.pdmodel.common.PDRectangle(dx, dy, box.width - 2f * dx, box.height - 2f * dy)
        }
        source.save(output)
    }

    /** Adds a transparent PNG signature to the lower-right of the final PDF page. */
    fun addSignature(source: PDDocument, signaturePng: File, output: File) {
        require(source.numberOfPages > 0) { "PDF has no pages" }
        require(signaturePng.exists() && signaturePng.length() > 0L) { "Signature image is missing" }
        val page = source.getPage(source.numberOfPages - 1)
        val image = com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject.createFromFileByContent(signaturePng, source)
        val box = page.mediaBox
        val width = (box.width * 0.28f).coerceAtMost(170f)
        val height = width * image.height.toFloat() / image.width.toFloat()
        com.tom_roush.pdfbox.pdmodel.PDPageContentStream(source, page, com.tom_roush.pdfbox.pdmodel.PDPageContentStream.AppendMode.APPEND, true, true).use { stream ->
            stream.drawImage(image, box.width - width - 36f, 36f, width, height)
        }
        source.save(output)
    }

    fun saveJpeg(bitmap: Bitmap, output: File, quality: Int): Long {
        FileOutputStream(output).use { bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(10, 100), it) }
        return output.length()
    }
}
