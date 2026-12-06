package com.digitalsaathi.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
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
        pageIndexes.forEach { index ->
            val page = source.getPage(index)
            page.rotation = (page.rotation + degrees + 360) % 360
        }
        source.save(output)
    }

    fun deletePages(source: PDDocument, pageIndexes: List<Int>, output: File) {
        require(source.numberOfPages - pageIndexes.distinct().size >= 1) { "At least one page must remain" }
        pageIndexes.distinct().sortedDescending().forEach { index ->
            require(index in 0 until source.numberOfPages) { "Invalid page number" }
            source.removePage(index)
        }
        source.save(output)
    }

    fun addWatermark(source: PDDocument, text: String, output: File) {
        require(text.isNotBlank()) { "Watermark text is required" }
        for (page in source.pages) {
            PDPageContentStream(source, page, PDPageContentStream.AppendMode.APPEND, true, true).use { stream ->
                stream.setNonStrokingColor(170, 170, 170)
                stream.setFont(PDType1Font.HELVETICA_BOLD, 34f)
                stream.beginText()
                stream.newLineAtOffset(72f, page.mediaBox.height / 2)
                stream.showText(text.take(80))
                stream.endText()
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

    fun transformPhoto(source: Bitmap, rotation: Float, brightness: Float, contrast: Float, maxWidth: Int, maxHeight: Int): Bitmap {
        val matrix = android.graphics.Matrix().apply { postRotate(rotation) }
        val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        val scale = min(maxWidth.toFloat() / rotated.width, maxHeight.toFloat() / rotated.height).coerceAtMost(1f)
        val w = (rotated.width * scale).toInt().coerceAtLeast(1)
        val h = (rotated.height * scale).toInt().coerceAtLeast(1)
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
