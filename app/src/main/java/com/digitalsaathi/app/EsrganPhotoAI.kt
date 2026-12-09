package com.digitalsaathi.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import org.tensorflow.lite.Interpreter
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

object EsrganPhotoAI {
    private const val MODEL_URL = "https://www.kaggle.com/api/v1/models/kaggle/esrgan-tf2/tfLite/esrgan-tf2/1/download"
    private const val MODEL_NAME = "esrgan.tflite"

    @Synchronized
    fun ensureModel(context: Context): File {
        val target = File(context.filesDir, MODEL_NAME)
        if (target.exists() && target.length() > 1_000_000L) return target
        val temporary = File(context.filesDir, "$MODEL_NAME.part")
        temporary.delete()
        val connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 30000
            readTimeout = 120000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "DigitalSaathi-Android")
        }
        try {
            connection.connect()
            if (connection.responseCode !in 200..299) throw IllegalStateException("मॉडल डाउनलोड नहीं हुआ (HTTP ${connection.responseCode})")
            GZIPInputStream(BufferedInputStream(connection.inputStream)).use { input ->
                var found = false
                while (true) {
                    val header = ByteArray(512)
                    var got = 0
                    while (got < 512) {
                        val n = input.read(header, got, 512 - got)
                        if (n < 0) break
                        got += n
                    }
                    if (got < 512 || header.all { it.toInt() == 0 }) break
                    val name = String(header, 0, 100).trim('\u0000', ' ')
                    val sizeText = String(header, 124, 12).trim('\u0000', ' ', '\n')
                    val size = sizeText.toLongOrNull(8)
                        ?: throw IllegalStateException("AI मॉडल archive का format गलत है")
                    if (size < 0L || size > 2_000_000_000L) throw IllegalStateException("AI मॉडल archive में file size गलत है")
                    if (name.endsWith(".tflite")) {
                        FileOutputStream(temporary).use { out ->
                            val buffer = ByteArray(8192)
                            var remaining = size
                            while (remaining > 0) {
                                val n = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                                if (n < 0) throw IllegalStateException("मॉडल फाइल अधूरी है")
                                out.write(buffer, 0, n)
                                remaining -= n
                            }
                        }
                        found = true
                        break
                    } else {
                        var remaining = size + ((512 - size % 512) % 512)
                        while (remaining > 0) {
                            val n = input.skip(remaining)
                            if (n <= 0) {
                                if (input.read() < 0) break
                                remaining--
                            } else remaining -= n
                        }
                    }
                }
                if (!found || temporary.length() < 1_000_000L) {
                    throw IllegalStateException("डाउनलोड में वैध TFLite मॉडल नहीं मिला")
                }
            }
            if (target.exists()) target.delete()
            if (!temporary.renameTo(target)) {
                temporary.copyTo(target, overwrite = true)
                temporary.delete()
            }
            if (target.length() < 1_000_000L) {
                target.delete()
                throw IllegalStateException("AI मॉडल फोन में सेव नहीं हो पाया")
            }
        } catch (e: Exception) {
            temporary.delete()
            if (!target.exists() || target.length() < 1_000_000L) target.delete()
            throw IllegalStateException(e.localizedMessage ?: "AI मॉडल डाउनलोड नहीं हो पाया। इंटरनेट जाँचें।", e)
        } finally { connection.disconnect() }
        return target
    }

    fun upscale(context: Context, source: Bitmap, scale: Int, enhance: Boolean = false): Bitmap {
        require(scale == 2 || scale == 4)
        require(source.width > 0 && source.height > 0)
        require(maxOf(source.width, source.height) <= 512) { "AI Enhance के लिए छोटी फोटो चुनें (अधिकतम 512px बड़ा किनारा)।" }
        require(source.width.toLong() * source.height.toLong() <= 1_125_000L) { "फोटो बहुत बड़ी है। छोटी फोटो चुनें।" }
        val model = ensureModel(context)
        val interpreter = Interpreter(model)
        try {
            val result = Bitmap.createBitmap(source.width * 4, source.height * 4, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(2500)
            val input = Array(1) { Array(50) { Array(50) { FloatArray(3) } } }
            val output = Array(1) { Array(200) { Array(200) { FloatArray(3) } } }
            var top = 0
            while (top < source.height) {
                var left = 0
                while (left < source.width) {
                    val cropW = minOf(50, source.width - left)
                    val cropH = minOf(50, source.height - top)
                    val crop = Bitmap.createBitmap(source, left, top, cropW, cropH)
                    val padded = Bitmap.createBitmap(50, 50, Bitmap.Config.ARGB_8888)
                    val tileCanvas = android.graphics.Canvas(padded)
                    val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)
                    tileCanvas.drawColor(Color.BLACK)
                    tileCanvas.drawBitmap(crop, null, android.graphics.Rect(0, 0, cropW, cropH), paint)
                    if (cropW < 50) tileCanvas.drawBitmap(crop,
                        android.graphics.Rect(cropW - 1, 0, cropW, cropH),
                        android.graphics.Rect(cropW, 0, 50, cropH), paint)
                    if (cropH < 50) tileCanvas.drawBitmap(padded,
                        android.graphics.Rect(0, cropH - 1, 50, cropH),
                        android.graphics.Rect(0, cropH, 50, 50), paint)
                    padded.getPixels(pixels, 0, 50, 0, 0, 50, 50)
                    for (y in 0 until 50) for (x in 0 until 50) {
                        val c = pixels[y * 50 + x]
                        input[0][y][x][0] = Color.red(c).toFloat()
                        input[0][y][x][1] = Color.green(c).toFloat()
                        input[0][y][x][2] = Color.blue(c).toFloat()
                    }
                    interpreter.run(input, output)
                    val outPixels = IntArray(200 * 200)
                    for (y in 0 until 200) for (x in 0 until 200) {
                        val rgb = output[0][y][x]
                        outPixels[y * 200 + x] = Color.rgb(rgb[0].toInt().coerceIn(0,255), rgb[1].toInt().coerceIn(0,255), rgb[2].toInt().coerceIn(0,255))
                    }
                    val tile = Bitmap.createBitmap(outPixels, 200, 200, Bitmap.Config.ARGB_8888)
                    val valid = Bitmap.createBitmap(tile, 0, 0, cropW * 4, cropH * 4)
                    android.graphics.Canvas(result).drawBitmap(valid, (left * 4).toFloat(), (top * 4).toFloat(), null)
                    crop.recycle()
                    padded.recycle()
                    tile.recycle()
                    valid.recycle()
                    left += cropW
                }
                top += minOf(50, source.height - top)
            }
            if (scale == 2) {
                val half = Bitmap.createScaledBitmap(result, source.width * 2, source.height * 2, true)
                result.recycle()
                return if (enhance) sharpen(half) else half
            }
            return if (enhance) sharpen(result) else result
        } finally { interpreter.close() }
    }

    private fun sharpen(bitmap: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = android.graphics.ColorMatrixColorFilter(floatArrayOf(
                1.12f,0f,0f,0f,0f, 0f,1.12f,0f,0f,0f, 0f,0f,1.12f,0f,0f, 0f,0f,0f,1f,0f
            ))
        }
        android.graphics.Canvas(out).drawBitmap(bitmap, 0f, 0f, paint)
        return out
    }
}
