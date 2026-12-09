package com.digitalsaathi.app

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.MultiFormatWriter
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Blue = Color(0xFF2367D1)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DigitalSaathiPublicApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DigitalSaathiPublicApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf("home") }
    var darkMode by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf(listOf<Uri>()) }
    var pdfs by remember { mutableStateOf(listOf<Uri>()) }
    var toolPdf by remember { mutableStateOf<Uri?>(null) }
    var message by remember { mutableStateOf("आपकी फाइलें इसी फोन पर प्रोसेस होती हैं।") }
    var busy by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf<Uri?>(null) }
    var outputName by remember { mutableStateOf("") }
    var outputMime by remember { mutableStateOf("application/pdf") }
    var photoRotation by remember { mutableFloatStateOf(0f) }
    var photoBrightness by remember { mutableFloatStateOf(0f) }
    var photoContrast by remember { mutableFloatStateOf(1f) }
    var photoTargetKb by remember { mutableStateOf("200") }
    var photoCropRatio by remember { mutableStateOf("1:1") }
    var photoResizeWidth by remember { mutableStateOf("1200") }
    var photoResizeHeight by remember { mutableStateOf("1200") }
    var photoKeepRatio by remember { mutableStateOf(true) }
    var aadhaarFront by remember { mutableStateOf<Uri?>(null) }
    var aadhaarBack by remember { mutableStateOf<Uri?>(null) }
    var enhance by remember { mutableStateOf(true) }
    var ocrText by remember { mutableStateOf("") }
    var ocrLanguage by remember { mutableStateOf("Hindi") }
    var passportWidth by remember { mutableStateOf("35") }
    var passportHeight by remember { mutableStateOf("45") }
    var passportCopies by remember { mutableStateOf("6") }
    var pdfPages by remember { mutableStateOf("1") }
    var watermarkText by remember { mutableStateOf("Digital Saathi") }
    var pdfPassword by remember { mutableStateOf("") }
    var qrContent by remember { mutableStateOf("") }
    var utilityText by remember { mutableStateOf("") }
    var barcodeContent by remember { mutableStateOf("") }
    var barcodeFormat by remember { mutableStateOf("CODE_128") }
    var scanResult by remember { mutableStateOf("") }
    var resumeName by remember { mutableStateOf("") }
    var resumePhone by remember { mutableStateOf("") }
    var resumeEmail by remember { mutableStateOf("") }
    var resumeSkills by remember { mutableStateOf("") }
    var resumeEducation by remember { mutableStateOf("") }
    var idName by remember { mutableStateOf("") }
    var idRole by remember { mutableStateOf("") }
    var idOrg by remember { mutableStateOf("") }
    var idNumber by remember { mutableStateOf("") }
    var bgBusy by remember { mutableStateOf(false) }
    var bgChoice by remember { mutableStateOf("Transparent") }
    var bgCustomHex by remember { mutableStateOf("#FFFFFF") }
    var signatureText by remember { mutableStateOf("") }
    var signaturePoints by remember { mutableStateOf(listOf<Offset>()) }
    var signatureCanvasWidth by remember { mutableFloatStateOf(1f) }
    var signatureCanvasHeight by remember { mutableFloatStateOf(1f) }

    fun keep(uri: Uri) {
        try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
    }
    // Decode large camera/gallery images with a bounded working resolution to avoid
    // OutOfMemoryError on mid-range phones. Keeps aspect ratio and EXIF-independent pixels.
    fun readBitmap(uri: Uri): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri).use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("फोटो का आकार पढ़ा नहीं जा सका")
        }
        val maxSide = 4096
        val maxPixels = 12_000_000L
        var sample = 1
        while (bounds.outWidth.toLong() / sample > maxSide ||
            bounds.outHeight.toLong() / sample > maxSide ||
            (bounds.outWidth.toLong() / sample) * (bounds.outHeight.toLong() / sample) > maxPixels) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri).use { input ->
            BitmapFactory.decodeStream(input, null, options)
                ?: throw IllegalArgumentException("फोटो नहीं खुली")
        }
    }
    fun fileUri(file: File): Uri = FileProvider.getUriForFile(context, context.packageName + ".provider", file)
    fun publishFile(file: File, mime: String): Uri {
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/DigitalSaathi")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val dest = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("डाउनलोड फोल्डर उपलब्ध नहीं है")
            try {
                context.contentResolver.openOutputStream(dest).use { out ->
                    file.inputStream().use { input -> input.copyTo(out ?: error("सेव नहीं हुआ")) }
                }
                val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                context.contentResolver.update(dest, done, null, null)
                return dest
            } catch (e: Exception) { context.contentResolver.delete(dest, null, null); throw e }
        }
        val dest = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), file.name)
        file.copyTo(dest, overwrite = true)
        return fileUri(dest)
    }
    fun share(uri: Uri, mime: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Digital Saathi से शेयर करें"))
    }
    fun savePdf(doc: PdfDocument, filename: String): Uri {
        val file = File(context.cacheDir, filename)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return publishFile(file, "application/pdf")
    }
    fun addBitmapPage(doc: PdfDocument, bitmap: Bitmap, pageNo: Int, landscape: Boolean = false) {
        val pw = if (landscape) 842 else 595
        val ph = if (landscape) 595 else 842
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, pageNo).create())
        val margin = 28f
        val scale = minOf((pw - margin * 2) / bitmap.width, (ph - margin * 2) / bitmap.height)
        val w = bitmap.width * scale
        val h = bitmap.height * scale
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        page.canvas.drawBitmap(bitmap, null, android.graphics.RectF((pw-w)/2, (ph-h)/2, (pw+w)/2, (ph+h)/2), paint)
        doc.finishPage(page)
    }
    fun enhanced(source: Bitmap): Bitmap {
        if (!enhance) return source
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix(floatArrayOf(
                1.18f,0f,0f,0f,-18f, 0f,1.18f,0f,0f,-18f, 0f,0f,1.18f,0f,-18f, 0f,0f,0f,1f,0f
            )))
        }
        Canvas(result).drawBitmap(source, 0f, 0f, paint)
        return result
    }

    val barcodeImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            var bmp: Bitmap? = null
            try {
                bmp = readBitmap(uri)
                val pixels = IntArray(bmp.width * bmp.height)
                bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
                val source = RGBLuminanceSource(bmp.width, bmp.height, pixels)
                val result = MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source)))
                scanResult = result.text
                message = "कोड सफलतापूर्वक पढ़ लिया गया।"
            } catch (e: Exception) {
                scanResult = ""
                message = "इस फोटो में QR/Barcode नहीं पढ़ पाया: ${e.localizedMessage ?: "त्रुटि"}"
            } finally {
                bmp?.recycle()
            }
        }
    }
    val documentScannerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if(result.resultCode==Activity.RESULT_OK) {
            val scan=GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val pdfUri=scan?.pdf?.uri
            if(pdfUri!=null) {
                try {
                    val file=File(context.cacheDir,"DigitalSaathi_SmartScan_${System.currentTimeMillis()}.pdf")
                    context.contentResolver.openInputStream(pdfUri).use{input->FileOutputStream(file).use{out->(input?:error("PDF नहीं मिली")).copyTo(out)}}
                    output=publishFile(file,"application/pdf");outputName="Smart Scanned PDF";outputMime="application/pdf"
                    message="${scan.pages?.size ?: 0} पेज की auto-cropped PDF सेव हो गई।"
                }catch(e:Exception){message="स्कैन PDF सेव नहीं हुई: ${e.localizedMessage ?: "त्रुटि"}"}
            } else message="स्कैन पूरा हुआ, लेकिन PDF परिणाम नहीं मिला।"
        } else if(result.resultCode==Activity.RESULT_CANCELED) message="स्कैन रद्द किया गया।"
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        uris.forEach(::keep)
        photos = uris
        message = if (uris.isEmpty()) "कोई फोटो नहीं चुनी गई" else "${uris.size} फोटो चुनी गईं। नीचे क्रम बदल सकते हैं।"
        output = null
    }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach(::keep)
        pdfs = uris
        message = if (uris.isEmpty()) "कोई PDF नहीं चुनी गई" else "${uris.size} PDF चुनी गईं।"
        output = null
    }
    val singlePdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        toolPdf = uri
        uri?.let(::keep)
        message = if (uri != null) "PDF चुनी गई। अब ऑपरेशन चुनें।" else message
        output = null
    }
    val frontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        aadhaarFront = uri
        uri?.let(::keep)
        message = if (uri != null) "ID Photo का Front चुना गया।" else message
    }
    val backPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        aadhaarBack = uri
        uri?.let(::keep)
        message = if (uri != null) "ID Photo का Back चुना गया।" else message
    }

    MaterialTheme(colorScheme = if (darkMode) darkColorScheme(primary = Blue, background = Color(0xFF111827), surface = Color(0xFF1F2937), onBackground = Color(0xFFF9FAFB), onSurface = Color(0xFFF9FAFB)) else lightColorScheme(primary = Blue, background = Color(0xFFF4F7FB), surface = Color.White, onBackground = Color(0xFF172B4D), onSurface = Color(0xFF172B4D))) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Digital Saathi", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            Text("Scanner • PDF • Photo", fontSize = 11.sp, color = Color.Gray)
                        }
                    },
                    navigationIcon = {
                        if (screen != "home") IconButton(onClick = { screen = "home"; output = null }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "वापस", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    actions = {
                        IconButton(onClick = { darkMode = !darkMode }) {
                            Icon(if (darkMode) Icons.Default.LightMode else Icons.Default.DarkMode, contentDescription = "Theme", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                )
            }
        ) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp).then(if (screen == "photos") Modifier else Modifier.verticalScroll(rememberScrollState()))) {
                if (screen == "home") {
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).background(Color(0xFFEAF1FF),RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center) {
                            Icon(Icons.Default.Apps,null,tint=Blue,modifier=Modifier.size(25.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Hello! 👋",fontSize=24.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
                            Text("Your documents, photos and tools in one place.",fontSize=12.sp,color=Color.Gray)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                        Surface(color=Color(0xFFDDF5E5),shape=RoundedCornerShape(50)) { Text("● Offline Ready",Modifier.padding(horizontal=10.dp,vertical=5.dp),fontSize=11.sp,color=Color(0xFF187A43),fontWeight=FontWeight.SemiBold) }
                        Surface(color=Color(0xFFE1EEFF),shape=RoundedCornerShape(50)) { Text("● Online AI",Modifier.padding(horizontal=10.dp,vertical=5.dp),fontSize=11.sp,color=Blue,fontWeight=FontWeight.SemiBold) }
                    }
                    Spacer(Modifier.height(22.dp))
                    HomeSectionTitle("PDF Tools")
                    HomeToolGrid(listOf(
                        HomeToolItem("Merge PDF","कई PDF जोड़ें",Icons.Default.MergeType,"merge"),
                        HomeToolItem("Split PDF","पेज अलग करें",Icons.Default.CallSplit,"pdf_tools"),
                        HomeToolItem("Compress","PDF का आकार घटाएं",Icons.Default.Compress,"pdf_tools"),
                        HomeToolItem("Image to PDF","फोटो से PDF",Icons.Default.PhotoLibrary,"photos"),
                        HomeToolItem("PDF to JPG","पेज को फोटो बनाएं",Icons.Default.Image,"pdf_tools"),
                        HomeToolItem("Edit Pages","Rotate, delete, reorder",Icons.Default.Edit,"pdf_tools")
                    )) { screen=it; output=null }
                    Spacer(Modifier.height(20.dp))
                    HomeSectionTitle("Photo Studio",Color(0xFF0C9B78))
                    HomeToolGrid(listOf(
                        HomeToolItem("Remove BG","Background हटाएं",Icons.Default.AutoFixHigh,"background_studio",Color(0xFF0C9B78)),
                        HomeToolItem("BG Color","रंग बदलें",Icons.Default.Palette,"background_studio",Color(0xFF0C9B78)),
                        HomeToolItem("Passport","Photo & print sheet",Icons.Default.Badge,"passport",Color(0xFF0C9B78)),
                        HomeToolItem("Photo Editor","Rotate, light, contrast",Icons.Default.Tune,"photo_tools",Color(0xFF0C9B78)),
                        HomeToolItem("Crop Photo","1:1, 4:3, 16:9",Icons.Default.Crop,"photo_tools",Color(0xFF0C9B78)),
                        HomeToolItem("Resize Photo","Custom pixel size",Icons.Default.AspectRatio,"photo_tools",Color(0xFF0C9B78)),
                        HomeToolItem("AI Enhance","फोटो सुधारें",Icons.Default.AutoAwesome,"photo_tools",Color(0xFF0C9B78)),
                        HomeToolItem("Photo Blur","फोटो blur करें",Icons.Default.BlurOn,"photo_tools",Color(0xFF0C9B78)),
                        HomeToolItem("Face Auto Crop","चेहरा पहचानकर crop",Icons.Default.Face,"photo_tools",Color(0xFF0C9B78)),
                        HomeToolItem("HEIC to JPG","फॉर्मेट बदलें",Icons.Default.Transform,"photo_tools",Color(0xFF0C9B78)),
                        HomeToolItem("Batch Photo","एक साथ कई फोटो",Icons.Default.Collections,"photo_tools",Color(0xFF0C9B78)),
                        HomeToolItem("Signature Maker","हस्ताक्षर PNG",Icons.Default.Draw,"signature",Color(0xFF0C9B78))
                    )) { screen=it; output=null }
                    Spacer(Modifier.height(20.dp))
                    HomeSectionTitle("Smart Tools")
                    HomeToolGrid(listOf(
                        HomeToolItem("OCR Scanner","Hindi / English text",Icons.Default.TextFields,"ocr"),
                        HomeToolItem("Document Scanner","Auto crop, multi-page",Icons.Default.DocumentScanner,"camera_scan"),
                        HomeToolItem("QR Generator","QR Code बनाएं",Icons.Default.QrCode,"qr"),
                        HomeToolItem("QR Scanner","QR / Barcode पढ़ें",Icons.Default.QrCodeScanner,"code_scan"),
                        HomeToolItem("Barcode Maker","CODE 128 बनाएं",Icons.Default.ViewWeek,"barcode"),
                        HomeToolItem("Text to PDF","लिखे टेक्स्ट की PDF",Icons.Default.Description,"text_pdf"),
                        HomeToolItem("ID Photo","Front + Back एक पेज",Icons.Default.CreditCard,"aadhaar"),
                        HomeToolItem("Resume Maker","Resume PDF",Icons.Default.Badge,"resume"),
                        HomeToolItem("ID Card Maker","ID Card PDF",Icons.Default.CreditCard,"id_card")
                    )) { screen=it; output=null }
                    Spacer(Modifier.height(18.dp))
                    Text("Digital Saathi • Version 2.7 • Files stay on your device",Modifier.fillMaxWidth(),color=Color.Gray,fontSize=11.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                } else if (screen == "photos") {
                    Spacer(Modifier.height(12.dp))
                    Text("फोटो से PDF", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("WhatsApp/Downloads से एक साथ कई फोटो चुनें।", color = Color.Gray, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.AddPhotoAlternate, null); Spacer(Modifier.width(8.dp)); Text("फोटो चुनें")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = enhance, onCheckedChange = { enhance = it })
                        Spacer(Modifier.width(8.dp))
                        Text("दस्तावेज़ की स्पष्टता बढ़ाएं", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                    }
                    if (photos.isNotEmpty()) {
                        Text("${photos.size} पेज • ऊपर/नीचे से क्रम बदलें", color = Blue, fontWeight = FontWeight.SemiBold)
                        LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(photos) { index, uri ->
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(Modifier.padding(8.dp)) {
                                        val bmp = remember(uri) { try { readBitmap(uri) } catch (_: Exception) { null } }
                                        if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.fillMaxWidth().height(112.dp), contentScale = ContentScale.Crop)
                                        Text("पेज ${index+1}", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            IconButton(onClick = { if (index > 0) photos = photos.toMutableList().also { val a=it[index-1]; it[index-1]=it[index]; it[index]=a } }, enabled = index > 0) { Icon(Icons.Default.ArrowUpward, "ऊपर") }
                                            IconButton(onClick = { if (index < photos.lastIndex) photos = photos.toMutableList().also { val a=it[index+1]; it[index+1]=it[index]; it[index]=a } }, enabled = index < photos.lastIndex) { Icon(Icons.Default.ArrowDownward, "नीचे") }
                                            IconButton(onClick = { photos = photos.filterIndexed { i, _ -> i != index } }) { Icon(Icons.Default.DeleteOutline, "हटाएं", tint = Color(0xFFB3261E)) }
                                        }
                                    }
                                }
                            }
                        }
                        Button(onClick = {
                            if (busy) return@Button
                            busy = true
                            try {
                                val doc = PdfDocument()
                                photos.forEachIndexed { i, uri ->
                                    val original = readBitmap(uri)
                                    val adjusted = enhanced(original)
                                    addBitmapPage(doc, adjusted, i+1)
                                    if (adjusted !== original) adjusted.recycle()
                                    original.recycle()
                                }
                                output = savePdf(doc, "DigitalSaathi_Photos_${System.currentTimeMillis()}.pdf")
                                outputName = "फोटो PDF"
                                message = "PDF तैयार है और Downloads/DigitalSaathi में सेव हो गई।"
                            } catch (e: Exception) { message = "PDF नहीं बनी: ${e.localizedMessage ?: "त्रुटि"}" }
                            finally { busy = false }
                        }, modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth=2.dp) else Icon(Icons.Default.PictureAsPdf, null)
                            Spacer(Modifier.width(8.dp)); Text(if (busy) "PDF बन रही है…" else "Preview / PDF बनाएं")
                        }
                    } else Spacer(Modifier.weight(1f))
                } else if (screen == "merge") {
                    Spacer(Modifier.height(12.dp))
                    Text("PDF मर्ज", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("एक या कई PDF चुनें। चुने हुए क्रम में एक PDF बनेगी।", color = Color.Gray, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text("PDF फाइलें चुनें") }
                    pdfs.forEachIndexed { i, uri ->
                        Card(Modifier.fillMaxWidth().padding(vertical=4.dp), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.padding(12.dp), verticalAlignment=Alignment.CenterVertically) {
                                Icon(Icons.Default.PictureAsPdf, null, tint=Blue)
                                Text(" PDF ${i+1}: ${uri.lastPathSegment?.substringAfterLast('/') ?: "चुनी गई फाइल"}", Modifier.weight(1f), maxLines=1)
                                IconButton(onClick={pdfs=pdfs.filterIndexed { ix, _ -> ix!=i }}) { Icon(Icons.Default.Close, "हटाएं") }
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = {
                        if (pdfs.isEmpty() || busy) return@Button
                        busy=true
                        try {
                            PDFBoxResourceLoader.init(context)
                            val merger = PDFMergerUtility()
                            val temps = pdfs.mapIndexed { i, uri ->
                                val f=File(context.cacheDir,"merge_${i}.pdf")
                                context.contentResolver.openInputStream(uri).use { input -> FileOutputStream(f).use { out -> (input ?: error("PDF नहीं खुली")).copyTo(out) } }
                                f
                            }
                            temps.forEach { merger.addSource(it) }
                            val dest=File(context.cacheDir,"DigitalSaathi_Merged.pdf")
                            merger.destinationFileName=dest.absolutePath
                            merger.mergeDocuments(MemoryUsageSetting.setupMainMemoryOnly())
                            output=publishFile(dest,"application/pdf")
                            outputName="मर्ज PDF"
                            message="PDF सफलतापूर्वक मर्ज हुई और सेव हो गई।"
                        } catch(e:Exception) { message="मर्ज नहीं हुई: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy=false }
                    }, modifier=Modifier.fillMaxWidth(), enabled=pdfs.isNotEmpty() && !busy) {
                        if(busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth=2.dp) else Text("PDF मर्ज करें")
                    }
                } else if (screen == "pdf_tools") {
                    Spacer(Modifier.height(12.dp))
                    Text("PDF Tools", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("PDF को 90° घुमाएं या कम आकार वाली PDF बनाएं।", color = Color.Gray, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { singlePdfPicker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text(if (toolPdf == null) "PDF फाइल चुनें" else "दूसरी PDF चुनें")
                    }
                    if (toolPdf != null) {
                        Card(Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Text(toolPdf!!.lastPathSegment?.substringAfterLast("/") ?: "PDF चुनी गई", Modifier.padding(14.dp), maxLines = 2)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = {
                        val uri = toolPdf ?: return@Button
                        if (busy) return@Button
                        busy = true
                        try {
                            val source = AdvancedPdfTools.load(context, uri)
                            val dest = File(context.cacheDir, "DigitalSaathi_Rotated_${System.currentTimeMillis()}.pdf")
                            AdvancedPdfTools.rotate(source, (0 until source.numberOfPages).toList(), 90, dest)
                            source.close()
                            output = publishFile(dest, "application/pdf")
                            outputName = "घुमाई गई PDF"
                            message = "सभी पेज 90° घुमा दिए गए।"
                        } catch (e: Exception) { message = "PDF नहीं घूमी: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy = false }
                    }, modifier = Modifier.fillMaxWidth(), enabled = toolPdf != null && !busy) { Text("PDF को 90° घुमाएं") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = pdfPages, onValueChange = { pdfPages = it.filter { ch -> ch.isDigit() || ch == ',' || ch == '-' } }, label = { Text("पेज नंबर (उदा. 1,3-5)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(onClick = {
                        val uri = toolPdf ?: return@Button
                        if (busy) return@Button
                        busy = true
                        try {
                            val source = AdvancedPdfTools.load(context, uri)
                            val indexes = mutableListOf<Int>()
                            pdfPages.split(',').forEach { token ->
                                val bits = token.trim().split('-')
                                val a = bits[0].toIntOrNull() ?: error("पेज नंबर गलत है")
                                val b = if (bits.size > 1) bits[1].toIntOrNull() ?: error("पेज रेंज गलत है") else a
                                require(a >= 1 && b >= a && b <= source.numberOfPages) { "पेज सीमा 1 से ${source.numberOfPages} तक है" }
                                (a..b).forEach { indexes.add(it - 1) }
                            }
                            val dest = File(context.cacheDir, "DigitalSaathi_Split_${System.currentTimeMillis()}.pdf")
                            AdvancedPdfTools.split(source, indexes.distinct(), dest)
                            source.close()
                            output = publishFile(dest, "application/pdf")
                            outputName = "PDF के चुने हुए पेज"
                            message = "${indexes.distinct().size} पेज की अलग PDF तैयार है।"
                        } catch (e: Exception) { message = "Split नहीं हुआ: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy = false }
                    }, modifier = Modifier.fillMaxWidth(), enabled = toolPdf != null && !busy) { Text("चुने हुए पेज अलग PDF बनाएं") }
                    Button(onClick = {
                        val uri = toolPdf ?: return@Button
                        if (busy) return@Button
                        busy = true
                        try {
                            val source = AdvancedPdfTools.load(context, uri)
                            val indexes = pdfPages.split(',').flatMap { token ->
                                val parts = token.trim().split('-')
                                val a = parts[0].toInt()
                                val b = if (parts.size > 1) parts[1].toInt() else a
                                require(a >= 1 && b >= a && b <= source.numberOfPages)
                                (a..b).map { it - 1 }
                            }.distinct()
                            val dest = File(context.cacheDir, "DigitalSaathi_DeletePages_${System.currentTimeMillis()}.pdf")
                            AdvancedPdfTools.deletePages(source, indexes, dest)
                            source.close()
                            output = publishFile(dest, "application/pdf")
                            outputName = "PDF पेज हटाए गए"
                            message = "${indexes.size} पेज हटाकर नई PDF तैयार।"
                        } catch (e: Exception) { message = "पेज नहीं हटे: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy = false }
                    }, modifier = Modifier.fillMaxWidth(), enabled = toolPdf != null && pdfPages.isNotBlank() && !busy) { Text("चुने हुए पेज हटाएं") }
                    OutlinedTextField(value = pdfPassword, onValueChange = { pdfPassword = it.take(64) }, label = { Text("PDF Password (कम से कम 4 अक्षर)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(onClick = {
                        val uri = toolPdf ?: return@Button
                        if (busy || pdfPassword.length < 4) { message = "कम से कम 4 अक्षर का पासवर्ड लिखें"; return@Button }
                        busy = true
                        try {
                            val source = AdvancedPdfTools.load(context, uri)
                            val dest = File(context.cacheDir, "DigitalSaathi_Protected_${System.currentTimeMillis()}.pdf")
                            AdvancedPdfTools.protect(source, pdfPassword, dest)
                            source.close()
                            output = publishFile(dest, "application/pdf")
                            outputName = "Password Protected PDF"
                            message = "PDF पर पासवर्ड लगाया गया। पासवर्ड सुरक्षित रखें।"
                        } catch (e: Exception) { message = "पासवर्ड नहीं लगा: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy = false }
                    }, modifier = Modifier.fillMaxWidth(), enabled = toolPdf != null && pdfPassword.length >= 4 && !busy) { Text("PDF पर Password लगाएं") }
                    OutlinedTextField(value = watermarkText, onValueChange = { watermarkText = it.take(50) }, label = { Text("Watermark टेक्स्ट") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(onClick = {
                        val uri = toolPdf ?: return@Button
                        if (busy) return@Button
                        busy = true
                        try {
                            val source = AdvancedPdfTools.load(context, uri)
                            val dest = File(context.cacheDir, "DigitalSaathi_Watermark_${System.currentTimeMillis()}.pdf")
                            AdvancedPdfTools.addWatermark(source, watermarkText, dest)
                            source.close()
                            output = publishFile(dest, "application/pdf")
                            outputName = "Watermark PDF"
                            message = "Watermark सभी पेज पर जोड़ा गया।"
                        } catch (e: Exception) { message = "Watermark नहीं लगा: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy = false }
                    }, modifier = Modifier.fillMaxWidth(), enabled = toolPdf != null && watermarkText.isNotBlank() && !busy) { Text("Watermark लगाएं") }
                    Button(onClick = {
                        val uri = toolPdf ?: return@Button
                        if (busy) return@Button
                        busy = true
                        try {
                            val source = AdvancedPdfTools.load(context, uri)
                            val dest = File(context.cacheDir, "DigitalSaathi_PageNumbers_${System.currentTimeMillis()}.pdf")
                            AdvancedPdfTools.addPageNumbers(source, dest)
                            source.close()
                            output = publishFile(dest, "application/pdf")
                            outputName = "Page Number PDF"
                            message = "सभी पेज पर नंबर लगाए गए।"
                        } catch (e: Exception) { message = "Page number नहीं लगे: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy = false }
                    }, modifier = Modifier.fillMaxWidth(), enabled = toolPdf != null && !busy) { Text("PDF में Page Number लगाएं") }
                    Button(onClick = {
                        val uri = toolPdf ?: return@Button
                        if (busy) return@Button
                        busy = true
                        try {
                            val source = File(context.cacheDir, "DigitalSaathi_PdfToImage_${System.currentTimeMillis()}.pdf")
                            context.contentResolver.openInputStream(uri).use { input -> FileOutputStream(source).use { out -> (input ?: error("PDF नहीं खुली")).copyTo(out) } }
                            val pfd = android.os.ParcelFileDescriptor.open(source, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
                            val renderer = android.graphics.pdf.PdfRenderer(pfd)
                            val dir = File(context.cacheDir, "pdf_pages_${System.currentTimeMillis()}").apply { mkdirs() }
                            for (i in 0 until renderer.pageCount) {
                                renderer.openPage(i).use { page ->
                                    val scale = minOf(1800f / page.width, 2400f / page.height).coerceAtMost(2f)
                                    val bitmap = Bitmap.createBitmap((page.width * scale).toInt().coerceAtLeast(1), (page.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                                    page.render(bitmap, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    FileOutputStream(File(dir, "page_${i+1}.jpg")).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                                    bitmap.recycle()
                                }
                            }
                            renderer.close(); pfd.close()
                            val zip = File(context.cacheDir, "DigitalSaathi_PDF_Images_${System.currentTimeMillis()}.zip")
                            java.util.zip.ZipOutputStream(FileOutputStream(zip)).use { zos ->
                                dir.listFiles()?.forEach { file ->
                                    zos.putNextEntry(java.util.zip.ZipEntry(file.name))
                                    file.inputStream().use { it.copyTo(zos) }
                                    zos.closeEntry()
                                }
                            }
                            output = publishFile(zip, "application/zip")
                            outputName = "PDF Pages JPG ZIP"
                            outputMime = "application/zip"
                            message = "PDF के सभी पेज JPG में बदलकर ZIP में सेव हुए।"
                        } catch (e: Exception) { message = "PDF to JPG नहीं हुआ: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy = false }
                    }, modifier = Modifier.fillMaxWidth(), enabled = toolPdf != null && !busy) { Text("PDF के पेज JPG में बदलें (ZIP)") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick={imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))},modifier=Modifier.fillMaxWidth()){Text("हस्ताक्षर की PNG चुनें (पहले Signature Maker में बनाएं)")}
                    Button(onClick={
                        val uri=toolPdf ?: return@Button
                        val sig=photos.firstOrNull() ?: run { message="पहले हस्ताक्षर PNG चुनें"; return@Button }
                        if(busy)return@Button
                        busy=true
                        try {
                            val source=AdvancedPdfTools.load(context,uri)
                            val sigBitmap=readBitmap(sig)
                            val sigFile=File(context.cacheDir,"signature_overlay_"+System.currentTimeMillis()+".png")
                            FileOutputStream(sigFile).use{sigBitmap.compress(Bitmap.CompressFormat.PNG,100,it)}
                            sigBitmap.recycle()
                            val dest=File(context.cacheDir,"DigitalSaathi_Signed_"+System.currentTimeMillis()+".pdf")
                            AdvancedPdfTools.addSignature(source,sigFile,dest)
                            source.close()
                            output=publishFile(dest,"application/pdf");outputName="Signed PDF";outputMime="application/pdf";message="हस्ताक्षर PDF के आखिरी पेज पर जुड़ गया।"
                        }catch(e:Exception){message="PDF पर हस्ताक्षर नहीं लगा: "+(e.localizedMessage ?: "त्रुटि")}
                        finally{busy=false}
                    },modifier=Modifier.fillMaxWidth(),enabled=toolPdf!=null&&photos.isNotEmpty()&&!busy){Text("PDF के आखिरी पेज पर Signature लगाएं")}
                    Button(onClick = {
                        val uri = toolPdf ?: return@Button
                        if (busy) return@Button
                        busy = true
                        try {
                            val dest = File(context.cacheDir, "DigitalSaathi_Compressed_${System.currentTimeMillis()}.pdf")
                            AdvancedPdfTools.compressImagesToPdf(context, uri, 65, dest)
                            output = publishFile(dest, "application/pdf")
                            outputName = "कम आकार वाली PDF"
                            message = "Compressed PDF तैयार है। ध्यान दें: पेज इमेज बनेंगे, टेक्स्ट select/search नहीं होगा।"
                        } catch (e: Exception) { message = "PDF compress नहीं हुई: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy = false }
                    }, modifier = Modifier.fillMaxWidth(), enabled = toolPdf != null && !busy) { Text("PDF का आकार घटाएं") }

                    Button(onClick = {
                        val uri=toolPdf ?: return@Button
                        try {
                            val source=AdvancedPdfTools.load(context,uri)
                            val indexes=pdfPages.split(',').flatMap { token -> val p=token.trim().split('-'); val a=p[0].toInt(); val b=if(p.size>1)p[1].toInt() else a; require(a>=1&&b>=a&&b<=source.numberOfPages); (a..b).map{it-1} }.distinct()
                            val dest=File(context.cacheDir,"DigitalSaathi_Extract_${System.currentTimeMillis()}.pdf")
                            AdvancedPdfTools.extract(source,indexes,dest); source.close()
                            output=publishFile(dest,"application/pdf");outputName="Extracted PDF";message="चुने हुए पेज अलग सेव हुए।"
                        }catch(e:Exception){message="Extract नहीं हुआ: ${e.localizedMessage ?: "त्रुटि"}"}
                    },modifier=Modifier.fillMaxWidth(),enabled=toolPdf!=null&&pdfPages.isNotBlank()&&!busy){Text("पेज Extract करें")}
                    Button(onClick = {
                        val uri=toolPdf ?: return@Button
                        try {
                            val source=AdvancedPdfTools.load(context,uri)
                            val order=pdfPages.split(',').map{it.trim().toInt()-1}
                            val dest=File(context.cacheDir,"DigitalSaathi_Reordered_${System.currentTimeMillis()}.pdf")
                            AdvancedPdfTools.rearrange(source,order,dest);source.close()
                            output=publishFile(dest,"application/pdf");outputName="Rearranged PDF";message="नए क्रम में PDF तैयार। सभी पेज नंबर क्रम से लिखें, जैसे 3,1,2"
                        }catch(e:Exception){message="Rearrange नहीं हुआ: ${e.localizedMessage ?: "सभी पेज नंबर एक बार लिखें"}"}
                    },modifier=Modifier.fillMaxWidth(),enabled=toolPdf!=null&&pdfPages.isNotBlank()&&!busy){Text("पेज का क्रम बदलें (जैसे 3,1,2)")}
                    Button(onClick = {
                        val uri=toolPdf ?: return@Button
                        try {
                            val source=AdvancedPdfTools.load(context,uri,pdfPassword)
                            val dest=File(context.cacheDir,"DigitalSaathi_Unlocked_${System.currentTimeMillis()}.pdf")
                            AdvancedPdfTools.unlock(source,dest);source.close()
                            output=publishFile(dest,"application/pdf");outputName="Unlocked PDF";message="यदि पासवर्ड सही था और अनुमति उपलब्ध थी, PDF सेव हो गई।"
                        }catch(e:Exception){message="PDF unlock नहीं हुई: ${e.localizedMessage ?: "पासवर्ड जांचें"}"}
                    },modifier=Modifier.fillMaxWidth(),enabled=toolPdf!=null&&!busy){Text("Password वाली PDF Unlock करें")}
                    Button(onClick = {
                        val uri=toolPdf ?: return@Button
                        try {
                            val source=AdvancedPdfTools.load(context,uri)
                            val dest=File(context.cacheDir,"DigitalSaathi_Cropped_${System.currentTimeMillis()}.pdf")
                            AdvancedPdfTools.cropMargins(source,0.05f,dest)
                            source.close()
                            output=publishFile(dest,"application/pdf");outputName="Cropped PDF";message="हर पेज के चारों ओर 5% margin crop किया गया।"
                        }catch(e:Exception){message="Crop नहीं हुआ: ${e.localizedMessage ?: "त्रुटि"}"}
                    },modifier=Modifier.fillMaxWidth(),enabled=toolPdf!=null&&!busy){Text("PDF के चारों ओर 5% Crop")}
                    Button(onClick = {
                        val uri=toolPdf ?: return@Button
                        val intent=Intent(Intent.ACTION_VIEW).apply{setDataAndType(uri,"application/pdf");addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)}
                        try{context.startActivity(intent)}catch(_:Exception){message="फोन में PDF viewer उपलब्ध नहीं है।"}
                    },modifier=Modifier.fillMaxWidth(),enabled=toolPdf!=null){Text("PDF Reader में खोलें")}

                } else if (screen == "ocr") {
                    Spacer(Modifier.height(12.dp))
                    Text("OCR Text Scanner", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("फोटो से टेक्स्ट फोन पर ही पहचानें। चुनी गई भाषा का bundled model offline काम करता है।", color = Color.Gray, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = ocrLanguage == "Hindi", onClick = { ocrLanguage = "Hindi" }, label = { Text("हिंदी") })
                        FilterChip(selected = ocrLanguage == "English", onClick = { ocrLanguage = "English" }, label = { Text("English") })
                    }
                    Button(onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.AddPhotoAlternate, null); Spacer(Modifier.width(8.dp)); Text(if (photos.isEmpty()) "टेक्स्ट वाली फोटो चुनें" else "दूसरी फोटो चुनें")
                    }
                    if (photos.isNotEmpty()) {
                        val preview = remember(photos.first()) { try { readBitmap(photos.first()) } catch (_: Exception) { null } }
                        if (preview != null) Image(preview.asImageBitmap(), null, Modifier.fillMaxWidth().height(150.dp), contentScale = ContentScale.Fit)
                    }
                    Button(onClick = {
                        val uri = photos.firstOrNull()
                        if (uri == null || busy) { message = "पहले टेक्स्ट वाली फोटो चुनें"; return@Button }
                        busy = true
                        ocrText = ""
                        try {
                            val bitmap = readBitmap(uri)
                            val recognizer = if (ocrLanguage == "Hindi") {
                                TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
                            } else {
                                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                            }
                            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                                .addOnSuccessListener { result ->
                                    ocrText = result.text
                                    message = if (result.text.isBlank()) "इस फोटो में पढ़ने योग्य टेक्स्ट नहीं मिला।" else "टेक्स्ट पहचान लिया गया।"
                                    bitmap.recycle()
                                    recognizer.close()
                                    busy = false
                                }
                                .addOnFailureListener { error ->
                                    message = "OCR नहीं हो पाया: ${error.localizedMessage ?: "त्रुटि"}"
                                    bitmap.recycle()
                                    recognizer.close()
                                    busy = false
                                }
                        } catch (e: Exception) {
                            message = "फोटो नहीं पढ़ी गई: ${e.localizedMessage ?: "त्रुटि"}"
                            busy = false
                        }
                    }, modifier = Modifier.fillMaxWidth(), enabled = photos.isNotEmpty() && !busy) {
                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(Icons.Default.DocumentScanner, null)
                        Spacer(Modifier.width(8.dp)); Text(if (busy) "टेक्स्ट पढ़ा जा रहा है…" else "फोटो से टेक्स्ट निकालें")
                    }
                    if (ocrText.isNotBlank()) {
                        OutlinedTextField(value = ocrText, onValueChange = { ocrText = it }, label = { Text("पहचाना गया टेक्स्ट (बदल सकते हैं)") }, modifier = Modifier.fillMaxWidth().weight(1f))
                        Button(onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, ocrText) }
                            context.startActivity(Intent.createChooser(send, "टेक्स्ट शेयर करें"))
                        }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(8.dp)); Text("टेक्स्ट शेयर करें") }
                        OutlinedButton(onClick={
                            try {
                                val doc=PdfDocument()
                                val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.BLACK;textSize=14f}
                                var pageNo=1
                                var page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,pageNo).create())
                                var y=48f
                                ocrText.lines().forEach { line ->
                                    if(line.isBlank()){y+=12f} else {
                                        var rest=line
                                        while(rest.isNotEmpty()) {
                                            var cut=rest.length
                                            while(cut>1 && paint.measureText(rest.substring(0,cut))>520f) cut--
                                            if(y>790f){doc.finishPage(page);pageNo++;page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,pageNo).create());y=48f}
                                            page.canvas.drawText(rest.substring(0,cut),38f,y,paint)
                                            rest=rest.substring(cut);y+=19f
                                        }
                                    }
                                }
                                doc.finishPage(page)
                                output=savePdf(doc,"DigitalSaathi_OCR_Text_"+System.currentTimeMillis()+".pdf")
                                outputName="OCR Text PDF";outputMime="application/pdf";message="OCR टेक्स्ट की PDF तैयार है। नोट: यह संस्करण selectable/searchable text की गारंटी नहीं देता।"
                            } catch(e:Exception){message="OCR PDF नहीं बनी: "+(e.localizedMessage ?: "त्रुटि")}
                        },modifier=Modifier.fillMaxWidth(),enabled=ocrText.isNotBlank()){Text("OCR टेक्स्ट की PDF बनाएं")}
                    } else Spacer(Modifier.weight(1f))
                } else if (screen == "qr") {
                    Spacer(Modifier.height(12.dp))
                    Text("QR Code Generator", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("कोई URL, टेक्स्ट या संपर्क जानकारी डालकर QR इमेज बनाएं।", color = Color.Gray, fontSize = 13.sp)
                    OutlinedTextField(value = qrContent, onValueChange = { qrContent = it }, label = { Text("Text या URL") }, modifier = Modifier.fillMaxWidth().weight(1f))
                    Button(onClick = {
                        if (qrContent.isBlank() || busy) { message = "QR में बदलने के लिए टेक्स्ट लिखें"; return@Button }
                        busy = true
                        try {
                            val matrix = QRCodeWriter().encode(qrContent, BarcodeFormat.QR_CODE, 900, 900)
                            val bitmap = Bitmap.createBitmap(900, 900, Bitmap.Config.ARGB_8888)
                            for (y in 0 until 900) for (x in 0 until 900) bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                            val file = File(context.cacheDir, "DigitalSaathi_QR_${System.currentTimeMillis()}.png")
                            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                            bitmap.recycle()
                            output = publishFile(file, "image/png")
                            outputName = "QR Code PNG"
                            outputMime = "image/png"
                            message = "QR Code तैयार है।"
                        } catch (e: Exception) { message = "QR नहीं बना: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy = false }
                    }, modifier = Modifier.fillMaxWidth(), enabled = qrContent.isNotBlank() && !busy) { Text("QR Code बनाएं") }
                } else if (screen == "text_pdf") {
                    Spacer(Modifier.height(12.dp))
                    Text("Text to PDF", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    OutlinedTextField(value = utilityText, onValueChange = { utilityText = it }, label = { Text("अपना टेक्स्ट लिखें") }, modifier = Modifier.fillMaxWidth().weight(1f))
                    Button(onClick = {
                        if (utilityText.isBlank() || busy) { message = "पहले टेक्स्ट लिखें"; return@Button }
                        busy = true
                        try {
                            val doc = PdfDocument()
                            val lines = utilityText.split('\n')
                            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK; textSize = 12f }
                            var pageNo = 1
                            var page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNo).create())
                            var y = 42f
                            lines.forEach { line ->
                                var remaining = line
                                while (remaining.isNotEmpty()) {
                                    if (y > 800f) { doc.finishPage(page); pageNo++; page = doc.startPage(PdfDocument.PageInfo.Builder(595,842,pageNo).create()); y=42f }
                                    var cut = remaining.length
                                    while (cut > 1 && paint.measureText(remaining.substring(0,cut)) > 520f) cut--
                                    page.canvas.drawText(remaining.substring(0,cut), 38f, y, paint)
                                    remaining = remaining.substring(cut)
                                    y += 18f
                                }
                                y += 5f
                            }
                            doc.finishPage(page)
                            output = savePdf(doc, "DigitalSaathi_Text_${System.currentTimeMillis()}.pdf")
                            outputName = "Text PDF"
                            message = "टेक्स्ट PDF तैयार है।"
                        } catch (e: Exception) { message = "PDF नहीं बनी: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy = false }
                    }, modifier = Modifier.fillMaxWidth(), enabled = utilityText.isNotBlank() && !busy) { Text("PDF बनाएं") }
                } else if (screen == "camera_scan") {
                    Spacer(Modifier.height(12.dp))
                    Text("Smart Document Scanner", fontSize=22.sp, fontWeight=FontWeight.Bold, color=MaterialTheme.colorScheme.onSurface)
                    Text("Google ML Kit scanner से अपने आप किनारे पहचानें, crop/straighten करें और कई पेज एक PDF में जोड़ें।", color=Color.Gray, fontSize=13.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick={
                        val options=GmsDocumentScannerOptions.Builder()
                            .setGalleryImportAllowed(true)
                            .setPageLimit(30)
                            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_PDF, GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                            .build()
                        GmsDocumentScanning.getClient(options).getStartScanIntent(context as Activity)
                            .addOnSuccessListener { sender -> documentScannerLauncher.launch(IntentSenderRequest.Builder(sender).build()) }
                            .addOnFailureListener { e -> message="Scanner शुरू नहीं हुआ: ${e.localizedMessage ?: "त्रुटि"}" }
                    }, modifier=Modifier.fillMaxWidth(), enabled=!busy) { Icon(Icons.Default.DocumentScanner,null); Spacer(Modifier.width(8.dp)); Text("Auto Scan शुरू करें") }
                    Text("फीचर: Auto edge detection • Perspective correction • Multi-page • PDF/JPG", color=MaterialTheme.colorScheme.onSurface, fontSize=13.sp)
                    Spacer(Modifier.weight(1f))
                    Text("स्कैन पूरा होने पर PDF अपने आप Downloads/DigitalSaathi में सेव होगी।", color=Color.Gray, fontSize=12.sp)
                } else if (screen == "code_scan") {
                    Spacer(Modifier.height(12.dp))
                    Text("Live QR / Barcode Scanner", fontSize=22.sp, fontWeight=FontWeight.Bold, color=MaterialTheme.colorScheme.onSurface)
                    Text("कैमरे से सीधे QR Code और Barcode स्कैन करें। कैमरा permission की जरूरत Google scanner UI संभालता है।", color=Color.Gray, fontSize=13.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick={
                        GmsBarcodeScanning.getClient(context).startScan()
                            .addOnSuccessListener { barcode -> scanResult=barcode.rawValue.orEmpty(); message=if(scanResult.isBlank()) "कोई readable code नहीं मिला" else "QR/Barcode सफलतापूर्वक स्कैन हुआ।" }
                            .addOnFailureListener { e -> message="Scanner error: ${e.localizedMessage ?: "त्रुटि"}" }
                    },modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.QrCodeScanner,null);Spacer(Modifier.width(8.dp));Text("कैमरा से स्कैन करें")}
                    OutlinedButton(onClick={barcodeImagePicker.launch("image/*")},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Image,null);Spacer(Modifier.width(8.dp));Text("गैलरी से फोटो स्कैन करें")}
                    if(scanResult.isNotBlank()) OutlinedTextField(value=scanResult,onValueChange={scanResult=it},label={Text("पढ़ा गया परिणाम")},modifier=Modifier.fillMaxWidth().weight(1f))
                    else Spacer(Modifier.weight(1f))
                    if(scanResult.isNotBlank()) Button(onClick={val i=Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,scanResult)};context.startActivity(Intent.createChooser(i,"परिणाम शेयर करें"))},modifier=Modifier.fillMaxWidth()){Text("परिणाम शेयर करें")}
                } else if (screen == "background_studio") {
                    Spacer(Modifier.height(12.dp))
                    Text("AI Background Studio",fontSize=22.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
                    Text("Selfie/person फोटो से background हटाएं या रंग बदलें। AI segmentation फोन पर चलता है; पहली बार मॉडल डाउनलोड होने के लिए internet लग सकता है।",color=Color.Gray,fontSize=13.sp)
                    Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){ listOf("Transparent","White","Blue","Red","Green","Yellow","Pink","Black","Custom").forEach{v->FilterChip(selected=bgChoice==v,onClick={bgChoice=v},label={Text(v)})} }
                    OutlinedTextField(value=bgCustomHex,onValueChange={bgCustomHex=it.take(7)},label={Text("Custom HEX रंग (#RRGGBB)")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick={imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.AddPhotoAlternate,null);Spacer(Modifier.width(8.dp));Text(if(photos.isEmpty()) "फोटो चुनें" else "दूसरी फोटो चुनें")}
                    if(photos.isNotEmpty()) {
                        val preview=remember(photos.first()){try{readBitmap(photos.first())}catch(_:Exception){null}}
                        preview?.let{Image(it.asImageBitmap(),null,Modifier.fillMaxWidth().weight(1f),contentScale=ContentScale.Fit)}
                    } else Spacer(Modifier.weight(1f))
                    Button(onClick={
                        val uri=photos.firstOrNull()
                        if(uri==null||bgBusy){message="पहले फोटो चुनें";return@Button}
                        bgBusy=true
                        try {
                            var original=readBitmap(uri)
                            // Keep the full-resolution mask/compositing buffers within a safe phone-memory budget.
                            val outputMaxSide=2048
                            val outputScale=minOf(1f,outputMaxSide.toFloat()/maxOf(original.width,original.height))
                            if(outputScale<1f) {
                                val bounded=Bitmap.createScaledBitmap(original,(original.width*outputScale).toInt().coerceAtLeast(1),(original.height*outputScale).toInt().coerceAtLeast(1),true)
                                original.recycle()
                                original=bounded
                            }
                            val maxSide=1024
                            val scale=minOf(1f,maxSide.toFloat()/maxOf(original.width,original.height))
                            val inputBitmap=if(scale<1f) Bitmap.createScaledBitmap(original,(original.width*scale).toInt().coerceAtLeast(1),(original.height*scale).toInt().coerceAtLeast(1),true) else original
                            val options=SelfieSegmenterOptions.Builder().setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE).enableRawSizeMask().build()
                            Segmentation.getClient(options).process(InputImage.fromBitmap(inputBitmap,0))
                                .addOnSuccessListener { result ->
                                    try {
                                        // ML Kit mask can be lower-resolution than the source image.
                                        // Map every output pixel to the matching mask coordinate; never
                                        // read source pixels using mask coordinates (that crops the top-left).
                                        val maskBuffer=result.buffer.asFloatBuffer()
                                        maskBuffer.rewind()
                                        val mw=result.width
                                        val mh=result.height
                                        val maskValues=FloatArray(mw*mh)
                                        maskBuffer.get(maskValues)
                                        val outW=original.width
                                        val outH=original.height
                                        val pixels=IntArray(outW*outH)
                                        val bg=when(bgChoice){"White"->android.graphics.Color.WHITE;"Blue"->android.graphics.Color.rgb(35,100,210);"Red"->android.graphics.Color.RED;"Green"->android.graphics.Color.GREEN;"Yellow"->android.graphics.Color.YELLOW;"Pink"->android.graphics.Color.rgb(255,192,203);"Black"->android.graphics.Color.BLACK;else->try{android.graphics.Color.parseColor(bgCustomHex)}catch(_:Exception){android.graphics.Color.WHITE}}
                                        fun maskAt(x:Int,y:Int):Float = maskValues[y.coerceIn(0,mh-1)*mw+x.coerceIn(0,mw-1)].coerceIn(0f,1f)
                                        for(y in 0 until outH) {
                                            val fy=((y+0.5f)*mh/outH-0.5f).coerceIn(0f,(mh-1).toFloat())
                                            val y0=fy.toInt(); val y1=(y0+1).coerceAtMost(mh-1); val wy=fy-y0
                                            for(x in 0 until outW) {
                                                val fx=((x+0.5f)*mw/outW-0.5f).coerceIn(0f,(mw-1).toFloat())
                                                val x0=fx.toInt(); val x1=(x0+1).coerceAtMost(mw-1); val wx=fx-x0
                                                val top=maskAt(x0,y0)*(1f-wx)+maskAt(x1,y0)*wx
                                                val bottom=maskAt(x0,y1)*(1f-wx)+maskAt(x1,y1)*wx
                                                val p=(top*(1f-wy)+bottom*wy).coerceIn(0f,1f)
                                                // Smooth transition reduces jagged edges while retaining subject detail.
                                                val t=((p-0.18f)/(0.82f-0.18f)).coerceIn(0f,1f)
                                                val alpha=t*t*(3f-2f*t)
                                                val src=original.getPixel(x,y)
                                                if(bgChoice=="Transparent") {
                                                    pixels[y*outW+x]=(src and 0x00FFFFFF) or ((alpha*255f).toInt().shl(24))
                                                } else {
                                                    val inv=1f-alpha
                                                    pixels[y*outW+x]=android.graphics.Color.rgb(
                                                        (android.graphics.Color.red(src)*alpha+android.graphics.Color.red(bg)*inv).toInt(),
                                                        (android.graphics.Color.green(src)*alpha+android.graphics.Color.green(bg)*inv).toInt(),
                                                        (android.graphics.Color.blue(src)*alpha+android.graphics.Color.blue(bg)*inv).toInt()
                                                    )
                                                }
                                            }
                                        }
                                        val cutout=Bitmap.createBitmap(outW,outH,Bitmap.Config.ARGB_8888)
                                        cutout.setPixels(pixels,0,outW,0,0,outW,outH)
                                        val dest=File(context.cacheDir,"DigitalSaathi_BG_Removed_${System.currentTimeMillis()}.png")
                                        FileOutputStream(dest).use{cutout.compress(Bitmap.CompressFormat.PNG,100,it)}
                                        output=publishFile(dest,"image/png");outputName="Background "+bgChoice+" PNG";outputMime="image/png"
                                        message=if(bgChoice=="Transparent") "Transparent PNG सेव हो गई।" else "Background "+bgChoice+" रंग में बदल दिया गया।"
                                        cutout.recycle()
                                    }catch(e:Exception){message="Background process नहीं हुआ: ${e.localizedMessage ?: "त्रुटि"}"}
                                    finally{if(inputBitmap!==original)inputBitmap.recycle();original.recycle();bgBusy=false}
                                }
                                .addOnFailureListener { e -> if(inputBitmap!==original)inputBitmap.recycle();original.recycle();bgBusy=false;message="AI model नहीं चला: ${e.localizedMessage ?: "त्रुटि"}" }
                        }catch(e:Exception){bgBusy=false;message="फोटो नहीं खुली: ${e.localizedMessage ?: "त्रुटि"}"}
                    },modifier=Modifier.fillMaxWidth(),enabled=photos.isNotEmpty()&&!bgBusy){if(bgBusy) CircularProgressIndicator(Modifier.size(18.dp),strokeWidth=2.dp) else Text("AI से Background हटाएं")}
                } else if (screen == "signature") {
                    Spacer(Modifier.height(12.dp))
                    Text("Signature Maker",fontSize=22.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
                    Text("नीचे उंगली से अपना हस्ताक्षर बनाएं।",color=Color.Gray,fontSize=13.sp)
                    androidx.compose.foundation.Canvas(
                        modifier=Modifier.fillMaxWidth().height(230.dp).background(Color.White,RoundedCornerShape(12.dp))
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart={p->signaturePoints=signaturePoints+p},
                                    onDrag={change,_->signaturePoints=signaturePoints+change.position;change.consume()},
                                    onDragEnd={signaturePoints=signaturePoints+Offset(Float.NaN,Float.NaN)}
                                )
                            }
                    ) {
                        signatureCanvasWidth=size.width.coerceAtLeast(1f)
                        signatureCanvasHeight=size.height.coerceAtLeast(1f)
                        var previous:Offset?=null
                        signaturePoints.forEach { point ->
                            if(point.x.isNaN() || point.y.isNaN()) previous=null
                            else { previous?.let { drawLine(Color.Black,it,point,strokeWidth=5.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round) }; previous=point }
                        }
                    }
                    OutlinedButton(onClick={signaturePoints=emptyList()},modifier=Modifier.fillMaxWidth()){Text("हस्ताक्षर मिटाएं")}
                    Spacer(Modifier.weight(1f))
                    Button(onClick={
                        if(signaturePoints.size<2){message="पहले बॉक्स में उंगली से हस्ताक्षर बनाएं";return@Button}
                        try {
                            val bmp=Bitmap.createBitmap(1400,460,Bitmap.Config.ARGB_8888)
                            val c=Canvas(bmp);c.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
                            val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.BLACK;style=Paint.Style.STROKE;strokeWidth=12f;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND}
                            val path=android.graphics.Path();var started=false
                            signaturePoints.forEach { pt ->
                                if(pt.x.isNaN()||pt.y.isNaN()) started=false
                                else { val x=pt.x*1400f/signatureCanvasWidth; val y=pt.y*460f/signatureCanvasHeight; if(!started){path.moveTo(x,y);started=true}else path.lineTo(x,y) }
                            }
                            c.drawPath(path,p)
                            val f=File(context.cacheDir,"DigitalSaathi_Signature_"+System.currentTimeMillis()+".png")
                            FileOutputStream(f).use{bmp.compress(Bitmap.CompressFormat.PNG,100,it)}
                            bmp.recycle();output=publishFile(f,"image/png");outputName="Handwritten Signature PNG";outputMime="image/png";message="हस्तलिखित Signature PNG तैयार है।"
                        }catch(e:Exception){message="Signature नहीं बनी: "+(e.localizedMessage ?: "त्रुटि")}
                    },modifier=Modifier.fillMaxWidth(),enabled=signaturePoints.size>1){Text("Signature PNG बनाएं")}
                } else if (screen == "barcode") {
                    Spacer(Modifier.height(12.dp))
                    Text("Barcode Generator", fontSize=22.sp, fontWeight=FontWeight.Bold, color=MaterialTheme.colorScheme.onSurface)
                    OutlinedTextField(value=barcodeContent,onValueChange={barcodeContent=it},label={Text("Barcode में डालने वाला नंबर/टेक्स्ट")},modifier=Modifier.fillMaxWidth())
                    Spacer(Modifier.weight(1f))
                    Button(onClick={
                        if(barcodeContent.isBlank() || busy){message="पहले टेक्स्ट लिखें";return@Button}
                        busy=true
                        try {
                            val matrix=MultiFormatWriter().encode(barcodeContent,BarcodeFormat.CODE_128,1200,360)
                            val bmp=Bitmap.createBitmap(1200,360,Bitmap.Config.ARGB_8888)
                            for(y in 0 until 360) for(x in 0 until 1200) bmp.setPixel(x,y,if(matrix[x,y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                            val f=File(context.cacheDir,"DigitalSaathi_Barcode_${System.currentTimeMillis()}.png")
                            FileOutputStream(f).use{bmp.compress(Bitmap.CompressFormat.PNG,100,it)}
                            bmp.recycle(); output=publishFile(f,"image/png");outputName="Barcode PNG";outputMime="image/png";message="CODE 128 Barcode तैयार है।"
                        }catch(e:Exception){message="Barcode नहीं बना: ${e.localizedMessage ?: "त्रुटि"}"}finally{busy=false}
                    },modifier=Modifier.fillMaxWidth(),enabled=barcodeContent.isNotBlank()&&!busy){Text("Barcode PNG बनाएं")}
                } else if (screen == "resume") {
                    Spacer(Modifier.height(12.dp))
                    Text("Resume Maker",fontSize=22.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
                    OutlinedTextField(value=resumeName,onValueChange={resumeName=it},label={Text("पूरा नाम")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                    OutlinedTextField(value=resumePhone,onValueChange={resumePhone=it},label={Text("मोबाइल नंबर")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                    OutlinedTextField(value=resumeEmail,onValueChange={resumeEmail=it},label={Text("ईमेल")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                    OutlinedTextField(value=resumeEducation,onValueChange={resumeEducation=it},label={Text("शिक्षा")},modifier=Modifier.fillMaxWidth())
                    OutlinedTextField(value=resumeSkills,onValueChange={resumeSkills=it},label={Text("कौशल / अनुभव")},modifier=Modifier.fillMaxWidth().weight(1f))
                    Button(onClick={
                        if(resumeName.isBlank()||busy){message="नाम भरना जरूरी है";return@Button}
                        busy=true
                        try {
                            val doc=PdfDocument();val p=doc.startPage(PdfDocument.PageInfo.Builder(595,842,1).create());val c=p.canvas
                            val head=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.rgb(25,65,120);textSize=25f;typeface=android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD)}
                            val body=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.DKGRAY;textSize=14f}
                            c.drawText(resumeName,40f,65f,head);var y=100f
                            listOf("मोबाइल: $resumePhone","ईमेल: $resumeEmail","शिक्षा: $resumeEducation","कौशल / अनुभव: $resumeSkills").forEach{line->c.drawText(line,40f,y,body);y+=30f}
                            doc.finishPage(p);output=savePdf(doc,"DigitalSaathi_Resume_${System.currentTimeMillis()}.pdf");outputName="Resume PDF";message="Resume PDF तैयार है।"
                        }catch(e:Exception){message="Resume नहीं बना: ${e.localizedMessage ?: "त्रुटि"}"}finally{busy=false}
                    },modifier=Modifier.fillMaxWidth(),enabled=resumeName.isNotBlank()&&!busy){Text("Resume PDF बनाएं")}
                } else if (screen == "id_card") {
                    Spacer(Modifier.height(12.dp))
                    Text("ID Card Maker",fontSize=22.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
                    OutlinedTextField(value=idName,onValueChange={idName=it},label={Text("नाम")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                    OutlinedTextField(value=idRole,onValueChange={idRole=it},label={Text("पद / कक्षा")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                    OutlinedTextField(value=idOrg,onValueChange={idOrg=it},label={Text("संस्था / कंपनी")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                    OutlinedTextField(value=idNumber,onValueChange={idNumber=it},label={Text("ID नंबर")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                    Spacer(Modifier.weight(1f))
                    Button(onClick={
                        if(idName.isBlank()||busy){message="नाम भरना जरूरी है";return@Button}
                        busy=true
                        try {
                            val doc=PdfDocument();val p=doc.startPage(PdfDocument.PageInfo.Builder(340,215,1).create());val c=p.canvas
                            val bg=Paint().apply{color=android.graphics.Color.rgb(232,241,255)};c.drawRoundRect(8f,8f,332f,207f,18f,18f,bg)
                            val title=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.rgb(25,65,120);textSize=18f;typeface=android.graphics.Typeface.DEFAULT_BOLD}
                            val body=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.DKGRAY;textSize=13f}
                            c.drawText(idOrg.ifBlank{"IDENTITY CARD"},22f,38f,title);c.drawText(idName,22f,85f,title);c.drawText(idRole,22f,118f,body);c.drawText("ID: $idNumber",22f,150f,body)
                            doc.finishPage(p);output=savePdf(doc,"DigitalSaathi_ID_Card_${System.currentTimeMillis()}.pdf");outputName="ID Card PDF";message="ID Card PDF तैयार है। प्रिंट से पहले जानकारी जांचें।"
                        }catch(e:Exception){message="ID Card नहीं बना: ${e.localizedMessage ?: "त्रुटि"}"}finally{busy=false}
                    },modifier=Modifier.fillMaxWidth(),enabled=idName.isNotBlank()&&!busy){Text("ID Card PDF बनाएं")}
                } else if (screen == "passport") {
                    Spacer(Modifier.height(12.dp))
                    Text("Passport Photo Maker", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("फोटो चुनें और आकार/कॉपी सेट करें। यह फोटो को अनुपात के अनुसार crop करता है; AI background removal नहीं करता।", color = Color.Gray, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.AddPhotoAlternate, null); Spacer(Modifier.width(8.dp)); Text("फोटो चुनें") }

                    OutlinedButton(
                        onClick = {
                            val uri = photos.firstOrNull()
                            val widthMm = passportWidth.toIntOrNull()
                            val heightMm = passportHeight.toIntOrNull()
                            if (uri == null || widthMm == null || heightMm == null || widthMm <= 0 || heightMm <= 0 || busy) {
                                message = "पहले फोटो और सही पासपोर्ट आकार चुनें"
                                return@OutlinedButton
                            }
                            busy = true
                            try {
                                val bitmap = readBitmap(uri)
                                val options = FaceDetectorOptions.Builder()
                                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                                    .build()
                                val detector = FaceDetection.getClient(options)
                                detector.process(InputImage.fromBitmap(bitmap, 0))
                                    .addOnSuccessListener { faces ->
                                        try {
                                            val face = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                                            if (face == null) {
                                                message = "चेहरा नहीं मिला। कृपया साफ सामने से ली गई फोटो चुनें।"
                                            } else {
                                                val ratio = widthMm.toFloat() / heightMm.toFloat()
                                                val bounds = face.boundingBox
                                                var cropHeight = (bounds.height() * 2.65f).toInt().coerceAtLeast(1)
                                                var cropWidth = (cropHeight * ratio).toInt().coerceAtLeast(1)
                                                if (cropWidth > bitmap.width) {
                                                    cropWidth = bitmap.width
                                                    cropHeight = (cropWidth / ratio).toInt().coerceAtLeast(1)
                                                }
                                                if (cropHeight > bitmap.height) {
                                                    cropHeight = bitmap.height
                                                    cropWidth = (cropHeight * ratio).toInt().coerceAtLeast(1)
                                                }
                                                cropWidth = cropWidth.coerceAtMost(bitmap.width)
                                                cropHeight = cropHeight.coerceAtMost(bitmap.height)
                                                val centerX = bounds.centerX()
                                                val centerY = (bounds.centerY() + bounds.height() * 0.12f).toInt()
                                                val left = (centerX - cropWidth / 2).coerceIn(0, bitmap.width - cropWidth)
                                                val top = (centerY - cropHeight / 2).coerceIn(0, bitmap.height - cropHeight)
                                                val positioned = Bitmap.createBitmap(bitmap, left, top, cropWidth, cropHeight)
                                                val file = File(context.cacheDir, "DigitalSaathi_Passport_FacePositioned_" + System.currentTimeMillis() + ".jpg")
                                                FileOutputStream(file).use { positioned.compress(Bitmap.CompressFormat.JPEG, 95, it) }
                                                positioned.recycle()
                                                val saved = publishFile(file, "image/jpeg")
                                                photos = listOf(saved)
                                                output = saved
                                                outputName = "Passport Face Positioned Photo"
                                                outputMime = "image/jpeg"
                                                message = "चेहरा पासपोर्ट फ्रेम में सही जगह सेट कर दिया गया। अब 4×6 प्रिंट शीट बनाएं।"
                                            }
                                        } catch (e: Exception) {
                                            message = "Face positioning नहीं हो पाई: " + (e.localizedMessage ?: "त्रुटि")
                                        } finally {
                                            bitmap.recycle()
                                            detector.close()
                                            busy = false
                                        }
                                    }
                                    .addOnFailureListener { e ->
                                        bitmap.recycle()
                                        detector.close()
                                        busy = false
                                        message = "Face detection नहीं चला: " + (e.localizedMessage ?: "त्रुटि")
                                    }
                            } catch (e: Exception) {
                                busy = false
                                message = "फोटो नहीं खुली: " + (e.localizedMessage ?: "त्रुटि")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = photos.isNotEmpty() && !busy
                    ) {
                        Text(if (busy) "चेहरा सेट हो रहा है…" else "AI से Passport में Face Position करें")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = passportWidth, onValueChange = { passportWidth = it.filter(Char::isDigit).take(3) }, label = { Text("चौड़ाई mm") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = passportHeight, onValueChange = { passportHeight = it.filter(Char::isDigit).take(3) }, label = { Text("ऊंचाई mm") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = passportCopies, onValueChange = { passportCopies = it.filter(Char::isDigit).take(2) }, label = { Text("4×6 शीट पर कॉपी (1–12)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.weight(1f))
                    Button(onClick = {
                        val uri = photos.firstOrNull()
                        val wmm = passportWidth.toIntOrNull()
                        val hmm = passportHeight.toIntOrNull()
                        val copies = passportCopies.toIntOrNull()
                        if (uri == null || wmm == null || hmm == null || copies == null || wmm !in 10..100 || hmm !in 10..120 || copies !in 1..12 || busy) { message = "फोटो, सही mm आकार और 1–12 कॉपी चुनें"; return@Button }
                        busy = true
                        try {
                            val src = readBitmap(uri)
                            val pxW = (wmm * 300f / 25.4f).toInt().coerceAtLeast(1)
                            val pxH = (hmm * 300f / 25.4f).toInt().coerceAtLeast(1)
                            val ratio = pxW.toFloat() / pxH
                            val cropW: Int
                            val cropH: Int
                            if (src.width.toFloat() / src.height > ratio) { cropH = src.height; cropW = (cropH * ratio).toInt() } else { cropW = src.width; cropH = (cropW / ratio).toInt() }
                            val cropped = Bitmap.createBitmap(src, (src.width-cropW)/2, (src.height-cropH)/2, cropW, cropH)
                            val portrait = Bitmap.createScaledBitmap(cropped, pxW, pxH, true)
                            val grid = PassportSheetLayout.calculate(pxW, pxH, copies)
                            val count = copies
                            val sheet = Bitmap.createBitmap(PassportSheetLayout.SHEET_WIDTH, PassportSheetLayout.SHEET_HEIGHT, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(sheet)
                            canvas.drawColor(android.graphics.Color.WHITE)
                            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                            repeat(count) { i ->
                                val x = grid.startX + (i % grid.columns) * (pxW + PassportSheetLayout.GAP)
                                val y = grid.startY + (i / grid.columns) * (pxH + PassportSheetLayout.GAP)
                                canvas.drawBitmap(portrait, null, android.graphics.Rect(x, y, x + pxW, y + pxH), paint)
                            }
                            val pdf=PdfDocument()
                            val page=pdf.startPage(PdfDocument.PageInfo.Builder(288,432,1).create())
                            page.canvas.drawBitmap(sheet,null,android.graphics.Rect(0,0,288,432),paint)
                            pdf.finishPage(page)
                            output=savePdf(pdf,"DigitalSaathi_Passport_Sheet_${System.currentTimeMillis()}.pdf")
                            outputName="4×6 Passport Photo Sheet"
                            outputMime="application/pdf"
                            message="300 DPI पर crop की गई फोटो और 4×6 inch प्रिंट शीट PDF तैयार। शीट में $count कॉपी फिट हुईं।"
                            src.recycle(); cropped.recycle(); portrait.recycle(); sheet.recycle()
                        } catch (e: Exception) { message="Passport शीट नहीं बनी: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy=false }
                    }, modifier=Modifier.fillMaxWidth(), enabled=photos.isNotEmpty() && !busy) { Text("4×6 प्रिंट शीट PDF बनाएं") }
                } else if (screen == "photo_tools") {
                    Spacer(Modifier.height(12.dp))
                    Text("Photo Studio", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("फोटो फोन पर ही edit और compress करें।", color = Color.Gray, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { screen = "background_studio"; output = null }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.AutoFixHigh, null)
                        Spacer(Modifier.width(8.dp))
                        Text("AI Background Remover")
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.AddPhotoAlternate, null); Spacer(Modifier.width(8.dp)); Text(if (photos.isEmpty()) "फोटो चुनें" else "दूसरी फोटो चुनें")
                    }
                    if (photos.isNotEmpty()) {
                        Text("चुनी गई फोटो: 1", color = Blue)
                        Text("Rotation: ${photoRotation.toInt()}°")
                        Slider(value = photoRotation, onValueChange = { photoRotation = it }, valueRange = 0f..360f)
                        Text("Brightness: ${photoBrightness.toInt()}")
                        Slider(value = photoBrightness, onValueChange = { photoBrightness = it }, valueRange = -80f..80f)
                        Text("Contrast: ${"%.1f".format(photoContrast)}")
                        Slider(value = photoContrast, onValueChange = { photoContrast = it }, valueRange = 0.5f..2f)
                        OutlinedTextField(value = photoTargetKb, onValueChange = { photoTargetKb = it.filter(Char::isDigit).take(5) }, label = { Text("Target KB (उदाहरण: 200)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Text("Crop Ratio",color=MaterialTheme.colorScheme.onSurface,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
                        Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                            listOf("1:1","4:3","16:9","3:4","Original").forEach { ratio ->
                                FilterChip(selected=photoCropRatio==ratio,onClick={photoCropRatio=ratio},label={Text(ratio)})
                            }
                        }
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value=photoResizeWidth,onValueChange={photoResizeWidth=it.filter(Char::isDigit).take(5)},label={Text("Width px")},modifier=Modifier.weight(1f),singleLine=true)
                            OutlinedTextField(value=photoResizeHeight,onValueChange={photoResizeHeight=it.filter(Char::isDigit).take(5)},label={Text("Height px")},modifier=Modifier.weight(1f),singleLine=true)
                        }
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Switch(checked=photoKeepRatio,onCheckedChange={photoKeepRatio=it})
                            Spacer(Modifier.width(6.dp))
                            Text("Maintain aspect ratio",color=MaterialTheme.colorScheme.onSurface,fontSize=12.sp)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = {
                        val uri = photos.firstOrNull()
                        val target = photoTargetKb.toLongOrNull()
                        if (uri == null || target == null || target < 10L || busy) { message = "फोटो चुनें और 10 KB से बड़ा लक्ष्य लिखें"; return@Button }
                        busy = true
                        try {
                            val original = readBitmap(uri)
                            val targetWidth = photoResizeWidth.toIntOrNull()?.takeIf { it in 1..10000 } ?: error("Width 1 से 10000 px के बीच रखें")
                            val targetHeight = photoResizeHeight.toIntOrNull()?.takeIf { it in 1..10000 } ?: error("Height 1 से 10000 px के बीच रखें")
                            val edited = AdvancedPdfTools.transformPhoto(original, photoRotation, photoBrightness, photoContrast, targetWidth, targetHeight, photoKeepRatio)
                            val dest = File(context.cacheDir, "DigitalSaathi_Photo_${System.currentTimeMillis()}.jpg")
                            val actual = AdvancedPdfTools.compressPhotoToTarget(edited, target * 1024L, dest)
                            original.recycle()
                            edited.recycle()
                            output = publishFile(dest, "image/jpeg")
                            outputName = "Edited Photo"
                            outputMime = "image/jpeg"
                            message = "फोटो सेव हुई: ${actual / 1024} KB. यदि लक्ष्य हासिल न हुआ हो तो गुणवत्ता/आकार की सीमा हो सकती है।"
                        } catch (e: Exception) { message = "फोटो प्रोसेस नहीं हुई: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy = false }
                    }, modifier = Modifier.fillMaxWidth(), enabled = photos.isNotEmpty() && !busy) {
                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("फोटो Edit और Compress करें")
                    }

                    OutlinedButton(onClick={
                        val uri=photos.firstOrNull() ?: return@OutlinedButton
                        if(busy)return@OutlinedButton
                        busy=true
                        scope.launch {
                            try {
                                val dest=withContext(Dispatchers.IO) {
                                    val original=readBitmap(uri)
                                    val maxSide=500f
                                    val scale=minOf(1f,maxSide/maxOf(original.width,original.height))
                                    val input=if(scale<1f) Bitmap.createScaledBitmap(original,(original.width*scale).toInt().coerceAtLeast(1),(original.height*scale).toInt().coerceAtLeast(1),true) else original
                                    val enhanced=EsrganPhotoAI.upscale(context,input,2,true)
                                    val file=File(context.cacheDir,"DigitalSaathi_AI_Enhanced_"+System.currentTimeMillis()+".jpg")
                                    FileOutputStream(file).use{enhanced.compress(Bitmap.CompressFormat.JPEG,94,it)}
                                    enhanced.recycle()
                                    if(input!==original)input.recycle()
                                    original.recycle()
                                    file
                                }
                                output=publishFile(dest,"image/jpeg");outputName="AI Enhanced 2x Photo";outputMime="image/jpeg"
                                message="AI से फोटो 2x upscale और enhance हो गई। पहली बार मॉडल डाउनलोड होने के लिए इंटरनेट जरूरी है।"
                            } catch(e:Exception) {
                                message="AI Enhance नहीं हुआ: "+(e.localizedMessage ?: "त्रुटि")
                            } finally { busy=false }
                        }
                    },modifier=Modifier.fillMaxWidth(),enabled=photos.isNotEmpty()&&!busy){Text("AI Enhance + 2x Upscale")}
                    OutlinedButton(onClick={
                        val uri=photos.firstOrNull() ?: return@OutlinedButton
                        if(busy)return@OutlinedButton
                        try {
                            val original=readBitmap(uri)
                            val ratio=when(photoCropRatio) {
                                "4:3" -> 4f/3f
                                "16:9" -> 16f/9f
                                "3:4" -> 3f/4f
                                "Original" -> original.width.toFloat()/original.height
                                else -> 1f
                            }
                            val sourceRatio=original.width.toFloat()/original.height
                            val cropW: Int
                            val cropH: Int
                            if(sourceRatio>ratio){cropH=original.height;cropW=(cropH*ratio).toInt().coerceIn(1,original.width)}
                            else {cropW=original.width;cropH=(cropW/ratio).toInt().coerceIn(1,original.height)}
                            val cropped=Bitmap.createBitmap(original,(original.width-cropW)/2,(original.height-cropH)/2,cropW,cropH)
                            val file=File(context.cacheDir,"DigitalSaathi_Crop_"+System.currentTimeMillis()+".jpg")
                            FileOutputStream(file).use{cropped.compress(Bitmap.CompressFormat.JPEG,95,it)}
                            original.recycle();cropped.recycle()
                            output=publishFile(file,"image/jpeg");outputName="Cropped Photo";outputMime="image/jpeg";message="फोटो "+photoCropRatio+" अनुपात में crop हो गई।"
                        }catch(e:Exception){message="Photo crop नहीं हुआ: "+(e.localizedMessage ?: "त्रुटि")}
                    },modifier=Modifier.fillMaxWidth(),enabled=photos.isNotEmpty()&&!busy){Text("Crop Photo")}
                    OutlinedButton(onClick={
                        val uri=photos.firstOrNull() ?: return@OutlinedButton
                        val targetW=photoResizeWidth.toIntOrNull()
                        val targetH=photoResizeHeight.toIntOrNull()
                        if(targetW==null||targetH==null||targetW !in 64..8000||targetH !in 64..8000){message="Width और Height 64 से 8000 px के बीच रखें";return@OutlinedButton}
                        if(busy)return@OutlinedButton
                        try {
                            val original=readBitmap(uri)
                            val w:Int
                            val h:Int
                            if(photoKeepRatio){
                                val scale=minOf(targetW.toFloat()/original.width,targetH.toFloat()/original.height)
                                w=(original.width*scale).toInt().coerceAtLeast(1);h=(original.height*scale).toInt().coerceAtLeast(1)
                            }else{w=targetW;h=targetH}
                            val resized=Bitmap.createScaledBitmap(original,w,h,true)
                            val file=File(context.cacheDir,"DigitalSaathi_Resized_"+System.currentTimeMillis()+".jpg")
                            FileOutputStream(file).use{resized.compress(Bitmap.CompressFormat.JPEG,94,it)}
                            original.recycle();resized.recycle()
                            output=publishFile(file,"image/jpeg");outputName="Resized Photo";outputMime="image/jpeg";message="फोटो "+w+"×"+h+" px में resize हो गई।"
                        }catch(e:Exception){message="Resize नहीं हुआ: "+(e.localizedMessage ?: "त्रुटि")}
                    },modifier=Modifier.fillMaxWidth(),enabled=photos.isNotEmpty()&&!busy){Text("Resize Photo")}
                    OutlinedButton(onClick={
                        val uri=photos.firstOrNull() ?: return@OutlinedButton
                        try{
                            val bmp=readBitmap(uri);val dest=File(context.cacheDir,"DigitalSaathi_PNG_${System.currentTimeMillis()}.png")
                            FileOutputStream(dest).use{bmp.compress(Bitmap.CompressFormat.PNG,100,it)};bmp.recycle()
                            output=publishFile(dest,"image/png");outputName="PNG Image";outputMime="image/png";message="PNG image सेव हो गई।"
                        }catch(e:Exception){message="PNG conversion नहीं हुई: ${e.localizedMessage ?: "त्रुटि"}"}
                    },modifier=Modifier.fillMaxWidth(),enabled=photos.isNotEmpty()&&!busy){Text("PNG में Convert करें")}
                    OutlinedButton(onClick={
                        val uri=photos.firstOrNull() ?: return@OutlinedButton
                        try{
                            val bmp=readBitmap(uri);val dest=File(context.cacheDir,"DigitalSaathi_WebP_${System.currentTimeMillis()}.webp")
                            FileOutputStream(dest).use{if(android.os.Build.VERSION.SDK_INT>=30) bmp.compress(Bitmap.CompressFormat.WEBP_LOSSY,85,it) else bmp.compress(Bitmap.CompressFormat.WEBP,85,it)}
                            bmp.recycle();output=publishFile(dest,"image/webp");outputName="WebP Image";outputMime="image/webp";message="WebP image सेव हो गई।"
                        }catch(e:Exception){message="WebP conversion नहीं हुई: ${e.localizedMessage ?: "त्रुटि"}"}
                    },modifier=Modifier.fillMaxWidth(),enabled=photos.isNotEmpty()&&!busy){Text("WebP में Convert करें")}

                    OutlinedButton(onClick={
                        val uri=photos.firstOrNull() ?: return@OutlinedButton
                        try { val bmp=readBitmap(uri); val blur=AdvancedPdfTools.blurPhoto(bmp,18); val f=File(context.cacheDir,"DigitalSaathi_Blur_"+System.currentTimeMillis()+".jpg"); FileOutputStream(f).use{blur.compress(Bitmap.CompressFormat.JPEG,92,it)}; bmp.recycle();blur.recycle();output=publishFile(f,"image/jpeg");outputName="Blurred Photo";outputMime="image/jpeg";message="Blurred फोटो तैयार है।" } catch(e:Exception){message="Blur नहीं हुआ: "+(e.localizedMessage ?: "त्रुटि")}
                    },modifier=Modifier.fillMaxWidth(),enabled=photos.isNotEmpty()&&!busy){Text("Photo Blur करें")}
                    OutlinedButton(onClick={
                        val uri=photos.firstOrNull() ?: return@OutlinedButton
                        try { val bmp=readBitmap(uri); val opts=FaceDetectorOptions.Builder().setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE).build(); FaceDetection.getClient(opts).process(InputImage.fromBitmap(bmp,0)).addOnSuccessListener { faces -> try { val face=faces.maxByOrNull{it.boundingBox.width()*it.boundingBox.height()}; if(face==null) message="फोटो में चेहरा नहीं मिला।" else { val b=face.boundingBox; val side=minOf((maxOf(b.width(),b.height())*2.2f).toInt().coerceAtLeast(1),bmp.width,bmp.height); val left=(b.centerX()-side/2).coerceIn(0,(bmp.width-side).coerceAtLeast(0)); val top=(b.centerY()-side/2).coerceIn(0,(bmp.height-side).coerceAtLeast(0)); val crop=Bitmap.createBitmap(bmp,left,top,side,side); val f=File(context.cacheDir,"DigitalSaathi_FaceCrop_"+System.currentTimeMillis()+".jpg"); FileOutputStream(f).use{crop.compress(Bitmap.CompressFormat.JPEG,95,it)}; output=publishFile(f,"image/jpeg");outputName="Face Auto Crop";outputMime="image/jpeg";message="चेहरे के आसपास auto crop तैयार है।";crop.recycle() } } catch(e:Exception){message="Face crop नहीं हुआ: "+(e.localizedMessage ?: "त्रुटि")} finally{bmp.recycle()} }.addOnFailureListener{e->bmp.recycle();message="Face detection नहीं चला: "+(e.localizedMessage ?: "त्रुटि")} } catch(e:Exception){message="फोटो नहीं खुली: "+(e.localizedMessage ?: "त्रुटि")}
                    },modifier=Modifier.fillMaxWidth(),enabled=photos.isNotEmpty()&&!busy){Text("Face Auto Crop करें")}
                    OutlinedButton(onClick={
                        if(photos.isEmpty()){message="पहले एक या अधिक फोटो चुनें";return@OutlinedButton}
                        try {
                            val zip=File(context.cacheDir,"DigitalSaathi_Batch_JPG_"+System.currentTimeMillis()+".zip")
                            java.util.zip.ZipOutputStream(FileOutputStream(zip)).use{zos->
                                photos.forEachIndexed{index,uri->
                                    val bmp=readBitmap(uri)
                                    zos.putNextEntry(java.util.zip.ZipEntry("image_"+(index+1)+".jpg"))
                                    val stream=java.io.ByteArrayOutputStream()
                                    bmp.compress(Bitmap.CompressFormat.JPEG,90,stream)
                                    zos.write(stream.toByteArray());zos.closeEntry();bmp.recycle()
                                }
                            }
                            output=publishFile(zip,"application/zip");outputName="Batch JPG ZIP";outputMime="application/zip";message=photos.size.toString()+" फोटो JPG में बदलकर ZIP में सेव हुईं।"
                        }catch(e:Exception){message="Batch conversion नहीं हुई: "+(e.localizedMessage ?: "त्रुटि")}
                    },modifier=Modifier.fillMaxWidth(),enabled=photos.isNotEmpty()&&!busy){Text("सभी चुनी फोटो JPG में Convert करें (ZIP)")}

                    OutlinedButton(onClick={
                        if(photos.isEmpty()||busy){message="पहले फोटो चुनें";return@OutlinedButton}
                        busy=true
                        try {
                            val zip=File(context.cacheDir,"DigitalSaathi_Batch_PNG_"+System.currentTimeMillis()+".zip")
                            java.util.zip.ZipOutputStream(FileOutputStream(zip)).use{zos->
                                photos.forEachIndexed{index,uri->
                                    val bmp=readBitmap(uri)
                                    zos.putNextEntry(java.util.zip.ZipEntry("image_"+(index+1)+".png"))
                                    val stream=java.io.ByteArrayOutputStream()
                                    bmp.compress(Bitmap.CompressFormat.PNG,100,stream)
                                    zos.write(stream.toByteArray());zos.closeEntry();bmp.recycle()
                                }
                            }
                            output=publishFile(zip,"application/zip");outputName="Batch PNG ZIP";outputMime="application/zip";message=photos.size.toString()+" फोटो PNG में बदलकर ZIP में सेव हुईं।"
                        }catch(e:Exception){message="Batch PNG conversion नहीं हुई: "+(e.localizedMessage ?: "त्रुटि")}
                        finally{busy=false}
                    },modifier=Modifier.fillMaxWidth(),enabled=photos.isNotEmpty()&&!busy){Text("सभी चुनी फोटो PNG में Convert करें (ZIP)")}
                    OutlinedButton(onClick={
                        if(photos.isEmpty()||busy){message="पहले फोटो चुनें";return@OutlinedButton}
                        busy=true
                        try {
                            val zip=File(context.cacheDir,"DigitalSaathi_Batch_WebP_"+System.currentTimeMillis()+".zip")
                            java.util.zip.ZipOutputStream(FileOutputStream(zip)).use{zos->
                                photos.forEachIndexed{index,uri->
                                    val bmp=readBitmap(uri)
                                    zos.putNextEntry(java.util.zip.ZipEntry("image_"+(index+1)+".webp"))
                                    val stream=java.io.ByteArrayOutputStream()
                                    val format=if(Build.VERSION.SDK_INT>=30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
                                    bmp.compress(format,88,stream)
                                    zos.write(stream.toByteArray());zos.closeEntry();bmp.recycle()
                                }
                            }
                            output=publishFile(zip,"application/zip");outputName="Batch WebP ZIP";outputMime="application/zip";message=photos.size.toString()+" फोटो WebP में बदलकर ZIP में सेव हुईं।"
                        }catch(e:Exception){message="Batch WebP conversion नहीं हुई: "+(e.localizedMessage ?: "त्रुटि")}
                        finally{busy=false}
                    },modifier=Modifier.fillMaxWidth(),enabled=photos.isNotEmpty()&&!busy){Text("सभी चुनी फोटो WebP में Convert करें (ZIP)")}
                    OutlinedButton(onClick={
                        val uri=photos.firstOrNull() ?: return@OutlinedButton
                        try { val bmp=if(Build.VERSION.SDK_INT>=28) android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(context.contentResolver,uri)) else readBitmap(uri); val f=File(context.cacheDir,"DigitalSaathi_HEIC_to_JPG_"+System.currentTimeMillis()+".jpg"); FileOutputStream(f).use{bmp.compress(Bitmap.CompressFormat.JPEG,92,it)};bmp.recycle();output=publishFile(f,"image/jpeg");outputName="HEIC to JPG";outputMime="image/jpeg";message="यदि फोन का decoder HEIC/HEIF support करता है तो JPG बन गई।" } catch(e:Exception){message="HEIC/HEIF decode नहीं हुई: "+(e.localizedMessage ?: "त्रुटि")}
                    },modifier=Modifier.fillMaxWidth(),enabled=photos.isNotEmpty()&&!busy){Text("HEIC/HEIF को JPG में बदलें")}
                } else if (screen == "aadhaar") {
                    Spacer(Modifier.height(12.dp))
                    Text("ID Photo – Front & Back", fontSize=21.sp, fontWeight=FontWeight.Bold, color=MaterialTheme.colorScheme.onSurface)
                    Text("ID की Front और Back फोटो चुनें। दोनों एक A4 पेज पर साथ रखी जाएंगी।", color=Color.Gray, fontSize=13.sp)
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(onClick={frontPicker.launch(arrayOf("image/*"))}, modifier=Modifier.fillMaxWidth()) { Text(if(aadhaarFront==null) "Front Photo चुनें" else "✓ Front Photo चुनी गई") }
                    OutlinedButton(onClick={backPicker.launch(arrayOf("image/*"))}, modifier=Modifier.fillMaxWidth()) { Text(if(aadhaarBack==null) "Back Photo चुनें" else "✓ Back Photo चुनी गई") }
                    Spacer(Modifier.weight(1f))
                    Button(onClick={
                        if(aadhaarFront==null || aadhaarBack==null || busy) return@Button
                        busy=true
                        try {
                            val front=readBitmap(aadhaarFront!!)
                            val back=readBitmap(aadhaarBack!!)
                            val page=PdfDocument()
                            val p=page.startPage(PdfDocument.PageInfo.Builder(842,595,1).create())
                            val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                            val slotW=370f; val slotH=230f
                            fun drawFit(b:Bitmap,x:Float) {
                                val scale=minOf(slotW/b.width,slotH/b.height)
                                val w=b.width*scale; val h=b.height*scale
                                p.canvas.drawBitmap(b,null,android.graphics.RectF(x+(slotW-w)/2, (595-h)/2, x+(slotW+w)/2, (595+h)/2),paint)
                            }
                            drawFit(front,32f); drawFit(back,440f)
                            page.finishPage(p)
                            output=savePdf(page,"DigitalSaathi_ID_Photo_Front_Back_${System.currentTimeMillis()}.pdf")
                            outputName="ID Photo Front + Back PDF"
                            front.recycle(); back.recycle()
                            message="ID Photo के Front और Back दोनों एक A4 पेज पर सेव हो गए। कृपया प्रिंट से पहले जांचें।"
                        } catch(e:Exception) { message="PDF नहीं बनी: ${e.localizedMessage ?: "त्रुटि"}" }
                        finally { busy=false }
                    }, modifier=Modifier.fillMaxWidth(), enabled=aadhaarFront!=null && aadhaarBack!=null && !busy) { Text("एक A4 PDF बनाएं") }
                }
                Spacer(Modifier.height(8.dp))
                if (message.isNotBlank()) Text(message, color=Blue, fontSize=12.sp, modifier=Modifier.padding(bottom=8.dp))
                if (output != null) {
                    Card(colors=CardDefaults.cardColors(containerColor=Color(0xFFE5F2E8))) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment=Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, null, tint=Color(0xFF237A43))
                            Text(" ${outputName} तैयार है", Modifier.weight(1f), color=MaterialTheme.colorScheme.onSurface, fontWeight=FontWeight.SemiBold)
                            TextButton(onClick={share(output!!,outputMime)}) { Text("शेयर") }
                        }
                    }
                }
            }
        }
    }
}


private data class HomeToolItem(
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val screen: String,
    val tint: Color = Blue
)

@Composable
private fun HomeSectionTitle(title: String, tint: Color? = null) {
    Text(title, color=tint ?: MaterialTheme.colorScheme.onSurface, fontSize=17.sp, fontWeight=FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeToolGrid(items: List<HomeToolItem>, onOpen: (String) -> Unit) {
    FlowRow(
        modifier=Modifier.fillMaxWidth(),
        maxItemsInEachRow=3,
        horizontalArrangement=Arrangement.spacedBy(8.dp),
        verticalArrangement=Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            HomeToolTile(item, Modifier.weight(1f), onOpen)
        }
    }
}

@Composable
private fun HomeToolTile(item: HomeToolItem, modifier: Modifier = Modifier, onOpen: (String) -> Unit) {
    Card(
        modifier=modifier.heightIn(min=94.dp).clickable { onOpen(item.screen) },
        colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),
        shape=RoundedCornerShape(14.dp),
        elevation=CardDefaults.cardElevation(defaultElevation=1.dp)
    ) {
        Column(
            modifier=Modifier.fillMaxWidth().padding(horizontal=4.dp,vertical=12.dp),
            horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.Center
        ) {
            Icon(item.icon,contentDescription=item.title,tint=item.tint,modifier=Modifier.size(23.dp))
            Spacer(Modifier.height(7.dp))
            Text(item.title,color=MaterialTheme.colorScheme.onSurface,fontSize=11.sp,fontWeight=FontWeight.SemiBold,maxLines=2,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            Text(item.subtitle,color=Color.Gray,fontSize=9.sp,maxLines=2,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

