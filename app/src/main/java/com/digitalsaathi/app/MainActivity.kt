package com.digitalsaathi.app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Matrix
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import com.google.mlkit.vision.common.InputImage

private val Navy = Color(0xFF15345B)
private val Blue = Color(0xFF2878D0)
private val Pale = Color(0xFFF3F7FC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DigitalSaathiApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DigitalSaathiApp() {
    var tab by remember { mutableStateOf("होम") }
    var selectedTool by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }

    Scaffold(
        containerColor = Pale,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Digital Saathi", fontWeight = FontWeight.Bold, color = Navy)
                        Text("आपके हर डिजिटल काम का साथी", fontSize = 11.sp, color = Color.Gray)
                    }
                },
                actions = {
                    IconButton(onClick = { tab = "प्रोफाइल" }) {
                        Icon(Icons.Default.AccountCircle, contentDescription = "Profile", tint = Navy)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                listOf(
                    "होम" to Icons.Default.Home,
                    "टूल्स" to Icons.Default.Build,
                    "फॉर्म" to Icons.Default.Description,
                    "एग्जाम" to Icons.Default.School
                ).forEach { (label, icon) ->
                    NavigationBarItem(
                        selected = tab == label,
                        onClick = { tab = label; selectedTool = null },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            when {
                selectedTool != null -> ToolDetail(selectedTool!!) { selectedTool = null }
                tab == "होम" -> HomeScreen(
                    search = search,
                    onSearch = { search = it },
                    onTool = { selectedTool = it },
                    onTab = { tab = it }
                )
                tab == "टूल्स" -> ToolsScreen(search, { search = it }) { selectedTool = it }
                tab == "फॉर्म" -> FormScreen()
                tab == "एग्जाम" -> ExamScreen()
                else -> ProfileScreen()
            }
        }
    }
}

@Composable
fun HomeScreen(search: String, onSearch: (String) -> Unit, onTool: (String) -> Unit, onTab: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Navy), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(20.dp)) {
                    Text("नमस्ते! 👋", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("आपका डिजिटल काम आसान बनाने के लिए हम यहाँ हैं।", color = Color.White.copy(alpha = .9f))
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = search, onValueChange = onSearch,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("कौन-सा काम करना है?") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color.White, unfocusedBorderColor = Color.White
                        )
                    )
                }
            }
        }
        item { SectionTitle("लोकप्रिय टूल्स", "सभी देखें") { onTab("टूल्स") } }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeTile("PDF टूल्स", "PDF और डॉक्यूमेंट", Icons.Default.PictureAsPdf, Modifier.weight(1f)) { onTool("PDF टूल्स") }
                    HomeTile("फोटो टूल्स", "फोटो तैयार करें", Icons.Default.Image, Modifier.weight(1f)) { onTool("फोटो टूल्स") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeTile("फॉर्म सहायक", "चेकलिस्ट बनाएं", Icons.Default.Assignment, Modifier.weight(1f)) { onTab("फॉर्म") }
                    HomeTile("मॉक टेस्ट", "ज्ञान परखें", Icons.Default.Quiz, Modifier.weight(1f)) { onTab("एग्जाम") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeTile("पासपोर्ट फोटो", "प्रिंट शीट बनाएँ", Icons.Default.Badge, Modifier.weight(1f)) { onTool("पासपोर्ट फोटो मेकर") }
                    HomeTile("QR टूल", "QR बनाएँ/पढ़ें", Icons.Default.QrCode, Modifier.weight(1f)) { onTool("QR और बिजनेस") }
                }
            }
        }
        item { SectionTitle("आपके लिए", null, null) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(16.dp)) {
                    Text("एक ही जगह पर उपयोगी डिजिटल सुविधाएँ", fontWeight = FontWeight.Bold, color = Navy)
                    Text("शुरुआती संस्करण में टूल्स ऑफलाइन और बिना अकाउंट के इस्तेमाल किए जा सकते हैं।", color = Color.Gray, fontSize = 13.sp)
                }
            }
        }
        item { Text("Digital Saathi • Version 1.8", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.fillMaxWidth()) }
    }
}

@Composable
fun SectionTitle(title: String, action: String?, onAction: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
        if (action != null && onAction != null) Text(action, color = Blue, modifier = Modifier.clickable { onAction() })
    }
}

@Composable
fun HomeTile(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier.clickable { onClick() }, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(15.dp).fillMaxWidth()) {
            Icon(icon, null, tint = Blue, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(12.dp))
            Text(title, fontWeight = FontWeight.Bold, color = Navy)
            Text(subtitle, fontSize = 11.sp, color = Color.Gray)
        }
    }
}

data class ToolItem(val title: String, val desc: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun ToolsScreen(search: String, onSearch: (String) -> Unit, onTool: (String) -> Unit) {
    val tools = listOf(
        ToolItem("PDF टूल्स", "PDF खोलें और साझा करें", Icons.Default.PictureAsPdf),
        ToolItem("फोटो टूल्स", "फोटो ब्राइटनेस, कॉन्ट्रास्ट, रोटेट और रिसाइज करें", Icons.Default.Image),
        ToolItem("पासपोर्ट फोटो मेकर", "एक A4 शीट पर 20 फोटो तैयार करें", Icons.Default.Badge),
        ToolItem("QR और बिजनेस", "QR बनाएँ और फोटो से पढ़ें", Icons.Default.QrCode),
        ToolItem("टेक्स्ट सहायक", "आवेदन और संदेश लिखें", Icons.Default.EditNote)
    ).filter { it.title.contains(search, true) || it.desc.contains(search, true) || search.isBlank() }
    Column(Modifier.padding(16.dp)) {
        OutlinedTextField(search, onSearch, Modifier.fillMaxWidth(), placeholder = { Text("टूल खोजें") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(tools) { item ->
                Card(Modifier.fillMaxWidth().clickable { onTool(item.title) }, colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(item.icon, null, tint = Blue, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.Bold, color = Navy)
                            Text(item.desc, color = Color.Gray, fontSize = 12.sp)
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun ToolDetail(name: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var chosenUri by remember { mutableStateOf<Uri?>(null) }
    var status by remember { mutableStateOf("यह टूल फोन पर ऑफलाइन काम करता है।") }
    var qrText by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var imageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var resizeWidth by remember { mutableStateOf("1200") }
    var jpegQuality by remember { mutableFloatStateOf(75f) }
    var photoBrightness by remember { mutableFloatStateOf(0f) }
    var photoContrast by remember { mutableFloatStateOf(1f) }
    var photoRotation by remember { mutableIntStateOf(0) }
    var decodedQr by remember { mutableStateOf("") }
    var pdfUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var selectedPreview by remember { mutableStateOf<Bitmap?>(null) }
    var aiBusy by remember { mutableStateOf(false) }
    var passportCropX by remember { mutableFloatStateOf(0.5f) }
    var passportCropY by remember { mutableFloatStateOf(0.5f) }
    fun persistRead(uri: Uri?) {
        if (uri != null) try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
    }
    fun displayName(uri: Uri): String {
        var name = uri.lastPathSegment ?: "चुनी गई फाइल"
        try {
            context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) name = c.getString(0) ?: name
            }
        } catch (_: Exception) { }
        return name
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        chosenUri = uri
        persistRead(uri)
        selectedPreview = uri?.let { try { context.contentResolver.openInputStream(it).use { input -> BitmapFactory.decodeStream(input) } } catch (_: Exception) { null } }
        status = if (uri != null && selectedPreview != null) "✓ फोटो चुनी गई: ${displayName(uri)}" else if (uri != null) "फोटो चुनी गई, लेकिन पढ़ी नहीं जा सकी।" else "कोई फोटो नहीं चुनी गई।"
    }
    val multiImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { persistRead(it) }
        imageUris = uris
        chosenUri = uris.firstOrNull()
        status = if (uris.isNotEmpty()) "${uris.size} फोटो चुनी गई हैं।" else "कोई फोटो नहीं चुनी गई।"
    }
    val multiPdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { persistRead(it) }
        pdfUris = uris
        chosenUri = uris.firstOrNull()
        status = if (uris.isNotEmpty()) "${uris.size} PDF चुनी गई हैं।" else "कोई PDF नहीं चुनी गई।"
    }
    val qrImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) try {
            val bmp = context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
            if (bmp == null) status = "इमेज नहीं पढ़ी जा सकी।" else {
                val pixels = IntArray(bmp.width * bmp.height); bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
                val source = com.google.zxing.RGBLuminanceSource(bmp.width, bmp.height, pixels)
                val binary = com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(source))
                decodedQr = com.google.zxing.MultiFormatReader().decode(binary).text
                status = "QR स्कैन सफल।"
            }
        } catch (_: Exception) { status = "इस फोटो में पढ़ने योग्य QR नहीं मिला।" }
    }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        chosenUri = uri
        persistRead(uri)
        pdfUris = if (uri != null) listOf(uri) else emptyList()
        status = if (uri != null) "✓ PDF चुनी गई: ${displayName(uri)}" else "कोई PDF नहीं चुनी गई।"
    }
    fun share(uri: Uri, mime: String, title: String) {
        val extension = when (mime) {
            "application/pdf" -> ".pdf"
            "image/png" -> ".png"
            "application/zip" -> ".zip"
            else -> ".jpg"
        }
        val safeName = "DigitalSaathi_${title.replace(Regex("[^A-Za-z0-9_-]"), "_")}_${System.currentTimeMillis()}$extension"
        val savedUri = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/DigitalSaathi")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val target = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Downloads में फाइल नहीं बन सकी")
                try {
                    context.contentResolver.openOutputStream(target)?.use { output ->
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            if (input == null) throw IllegalStateException("फाइल पढ़ी नहीं जा सकी")
                            input.copyTo(output ?: throw IllegalStateException("फाइल सेव नहीं हुई"))
                        }
                    } ?: throw IllegalStateException("फाइल सेव नहीं हुई")
                    val complete = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                    context.contentResolver.update(target, complete, null, null)
                    target
                } catch (e: Exception) {
                    context.contentResolver.delete(target, null, null)
                    throw e
                }
            } else {
                val folder = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "DigitalSaathi")
                if (!folder.exists()) folder.mkdirs()
                val target = File(folder, safeName)
                context.contentResolver.openInputStream(uri).use { input ->
                    FileOutputStream(target).use { output ->
                        (input ?: throw IllegalStateException("फाइल पढ़ी नहीं जा सकी")).copyTo(output)
                    }
                }
                androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".provider", target)
            }
        } catch (e: Exception) {
            Toast.makeText(context, "फोन में सेव नहीं हो सकी: ${e.localizedMessage ?: "त्रुटि"}", Toast.LENGTH_LONG).show()
            uri
        }
        if (savedUri != uri) Toast.makeText(context, "Downloads/DigitalSaathi में फाइल सेव हो गई।", Toast.LENGTH_LONG).show()
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime; putExtra(Intent.EXTRA_STREAM, savedUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, title))
    }
    fun writeBitmap(bitmap: Bitmap, fileName: String): Uri {
        val file = File(context.cacheDir, fileName)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        return androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".provider", file)
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("‹ वापस", color = Blue, modifier = Modifier.clickable { onBack() })
        Text(name, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Navy)
        when (name) {
            "PDF टूल्स" -> {
                Text("PDF चुनें और अपने डिवाइस के PDF रीडर में खोलें या साझा करें। फोटो को PDF में बदलना भी ऑफलाइन उपलब्ध है।", color = Color.Gray)
                if (pdfUris.isNotEmpty()) Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE5F2E8))) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text("✓ ${pdfUris.size} PDF चुनी गई", color = Color(0xFF176B35), fontWeight = FontWeight.Bold)
                        pdfUris.forEach { Text("📄 ${displayName(it)}", color = Navy, fontSize = 13.sp) }
                    }
                }
                Button(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text("PDF चुनें") }
                OutlinedButton(onClick = { multiPdfPicker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Text("कई PDF चुनकर मर्ज करें") }
                if (pdfUris.size > 1) Button(onClick = {
                    try {
                        com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(context)
                        val files = pdfUris.mapIndexed { index, uri ->
                            val file = File(context.cacheDir, "merge_$index.pdf")
                            context.contentResolver.openInputStream(uri).use { input -> FileOutputStream(file).use { output -> input!!.copyTo(output) } }
                            file
                        }
                        val output = File(context.cacheDir, "DigitalSaathi_Merged.pdf")
                        val merger = com.tom_roush.pdfbox.multipdf.PDFMergerUtility()
                        files.forEach { merger.addSource(it) }
                        merger.destinationFileName = output.absolutePath
                        merger.mergeDocuments(com.tom_roush.pdfbox.io.MemoryUsageSetting.setupMainMemoryOnly())
                        val outUri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".provider", output)
                        status = "${files.size} PDF सफलतापूर्वक मर्ज हुईं।"
                        share(outUri, "application/pdf", "मर्ज PDF साझा करें")
                    } catch (e: Exception) { status = "PDF मर्ज नहीं हो पाई: ${e.localizedMessage ?: "त्रुटि"}" }
                }, modifier = Modifier.fillMaxWidth()) { Text("चुनी PDF मर्ज करें") }
                Button(onClick = { multiImagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Image, null); Spacer(Modifier.width(8.dp)); Text("एक या कई फोटो चुनें") }
                if (chosenUri != null) {
                    OutlinedButton(onClick = {
                        try {
                            val bmp = context.contentResolver.openInputStream(chosenUri!!).use { BitmapFactory.decodeStream(it) }
                            if (bmp == null) { status = "फोटो पढ़ी नहीं जा सकी।" } else {
                                val doc = PdfDocument()
                                val sources = (if (imageUris.isNotEmpty()) imageUris else listOf(chosenUri!!))
                                sources.forEachIndexed { index, imageUri ->
                                    val source = context.contentResolver.openInputStream(imageUri).use { BitmapFactory.decodeStream(it) }
                                    if (source != null) {
                                        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, index + 1).create())
                                        val scale = minOf(555f / source.width, 802f / source.height)
                                        val w = (source.width * scale).toInt(); val h = (source.height * scale).toInt()
                                        page.canvas.drawBitmap(Bitmap.createScaledBitmap(source, w, h, true), (595-w)/2f, (842-h)/2f, null)
                                        doc.finishPage(page)
                                    }
                                }
                                val file = File(context.cacheDir, "DigitalSaathi_Images.pdf")
                                FileOutputStream(file).use { doc.writeTo(it) }; doc.close()
                                val out = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".provider", file)
                                status = "PDF तैयार है।"; share(out, "application/pdf", "PDF साझा करें")
                            }
                        } catch (e: Exception) { status = "PDF नहीं बन पाई: ${e.localizedMessage ?: "त्रुटि"}" }
                    }, modifier = Modifier.fillMaxWidth()) { Text("चुनी फोटो से PDF बनाएँ") }
                    OutlinedButton(onClick = { share(chosenUri!!, "application/pdf", "PDF साझा करें") }, modifier = Modifier.fillMaxWidth()) { Text("चुनी PDF साझा करें") }
                    OutlinedButton(onClick = {
                        try {
                            com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(context)
                            val source = File(context.cacheDir, "source_for_split.pdf")
                            context.contentResolver.openInputStream(chosenUri!!).use { input -> FileOutputStream(source).use { output -> input!!.copyTo(output) } }
                            val original = com.tom_roush.pdfbox.pdmodel.PDDocument.load(source)
                            if (original.numberOfPages < 2) { status = "इस PDF में केवल एक पेज है।"; original.close() } else {
                                val zipFile = File(context.cacheDir, "DigitalSaathi_SplitPages.zip")
                                java.util.zip.ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
                                    for (pageIndex in 0 until original.numberOfPages) {
                                        val onePage = com.tom_roush.pdfbox.pdmodel.PDDocument()
                                        onePage.importPage(original.getPage(pageIndex))
                                        val temp = File(context.cacheDir, "page_${pageIndex + 1}.pdf")
                                        onePage.save(temp); onePage.close()
                                        zip.putNextEntry(java.util.zip.ZipEntry("page_${pageIndex + 1}.pdf"))
                                        temp.inputStream().use { it.copyTo(zip) }
                                        zip.closeEntry()
                                    }
                                }
                                original.close()
                                val outUri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".provider", zipFile)
                                status = "PDF के अलग-अलग पेज ZIP में तैयार हैं।"
                                share(outUri, "application/zip", "अलग PDF पेज साझा करें")
                            }
                        } catch (e: Exception) { status = "PDF पेज अलग नहीं हुए: ${e.localizedMessage ?: "त्रुटि"}" }
                    }, modifier = Modifier.fillMaxWidth()) { Text("हर पेज की अलग PDF बनाएँ") }
                    OutlinedButton(onClick = {
                        try {
                            com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(context)
                            val source = File(context.cacheDir, "source_for_compress.pdf")
                            context.contentResolver.openInputStream(chosenUri!!).use { input -> FileOutputStream(source).use { output -> input!!.copyTo(output) } }
                            val document = com.tom_roush.pdfbox.pdmodel.PDDocument.load(source)
                            val output = File(context.cacheDir, "DigitalSaathi_Optimized.pdf")
                            document.save(output); document.close()
                            val outUri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".provider", output)
                            status = "PDF दोबारा सेव हो गई। आकार में कमी की गारंटी नहीं है।"
                            share(outUri, "application/pdf", "PDF साझा करें")
                        } catch (e: Exception) { status = "PDF प्रोसेस नहीं हुई: ${e.localizedMessage ?: "त्रुटि"}" }
                    }, modifier = Modifier.fillMaxWidth()) { Text("PDF दोबारा सेव करें") }
                }
            }
            "पासपोर्ट फोटो मेकर" -> {
                Text("एक फोटो चुनें और A4 शीट पर 20 पासपोर्ट-साइज फोटो वाली PDF बनाएँ। प्रोसेस फोन पर ऑफलाइन होगा।", color = Color.Gray)
                Button(onClick = { imagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.AddPhotoAlternate, null); Spacer(Modifier.width(8.dp)); Text("फोटो चुनें")
                }
                if (chosenUri != null) {
                    Text("चुनी गई फोटो से 35 × 45 mm के 20 फोटो बनेंगे।", color = Blue)
                    Text("फोटो की स्थिति सेट करें — बाएँ/दाएँ", color = Navy, fontWeight = FontWeight.SemiBold)
                    Slider(value = passportCropX, onValueChange = { passportCropX = it }, valueRange = 0f..1f)
                    Text("फोटो की स्थिति सेट करें — ऊपर/नीचे", color = Navy, fontWeight = FontWeight.SemiBold)
                    Slider(value = passportCropY, onValueChange = { passportCropY = it }, valueRange = 0f..1f)
                    OutlinedButton(onClick = { passportCropX = 0.5f; passportCropY = 0.5f }) { Text("Crop रीसेट") }
                    Button(
                        onClick = {
                            val inputBitmap = selectedPreview
                            if (inputBitmap == null) status = "पहले फोटो चुनें।"
                            else {
                                aiBusy = true
                                status = "AI Background Remove चल रहा है…"
                                val options = SelfieSegmenterOptions.Builder().setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE).build()
                                val segmenter = Segmentation.getClient(options)
                                segmenter.process(InputImage.fromBitmap(inputBitmap, 0))
                                    .addOnSuccessListener { result ->
                                        try {
                                            val mask = result.buffer
                                            val mw = result.width
                                            val mh = result.height
                                            val probabilities = mask.asFloatBuffer()
                                            val output = Bitmap.createBitmap(inputBitmap.width, inputBitmap.height, Bitmap.Config.ARGB_8888)
                                            val pixels = IntArray(inputBitmap.width * inputBitmap.height)
                                            inputBitmap.getPixels(pixels, 0, inputBitmap.width, 0, 0, inputBitmap.width, inputBitmap.height)
                                            for (y in 0 until inputBitmap.height) for (x in 0 until inputBitmap.width) {
                                                val mx = (x.toFloat() * mw / inputBitmap.width).toInt().coerceIn(0, mw - 1)
                                                val my = (y.toFloat() * mh / inputBitmap.height).toInt().coerceIn(0, mh - 1)
                                                val p = probabilities.get(my * mw + mx).coerceIn(0f, 1f)
                                                val idx = y * inputBitmap.width + x
                                                val old = pixels[idx]
                                                val alpha = (android.graphics.Color.alpha(old) * p).toInt().coerceIn(0, 255)
                                                pixels[idx] = (old and 0x00FFFFFF) or (alpha shl 24)
                                            }
                                            output.setPixels(pixels, 0, inputBitmap.width, 0, 0, inputBitmap.width, inputBitmap.height)
                                            selectedPreview = output
                                            val outFile = File(context.cacheDir, "DigitalSaathi_AI_Background_Removed.png")
                                            FileOutputStream(outFile).use { output.compress(Bitmap.CompressFormat.PNG, 100, it) }
                                            val outUri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".provider", outFile)
                                            status = "✓ AI से बैकग्राउंड हट गया। पारदर्शी PNG तैयार है।"
                                            share(outUri, "image/png", "AI Background Removed फोटो")
                                        } catch (e: Exception) { status = "AI फोटो तैयार नहीं हुई।" }
                                        finally { aiBusy = false; segmenter.close() }
                                    }
                                    .addOnFailureListener {
                                        aiBusy = false
                                        segmenter.close()
                                        status = "AI मॉडल नहीं चल पाया। दोबारा कोशिश करें।"
                                    }
                            }
                        },
                        enabled = chosenUri != null && !aiBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (aiBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.AutoFixHigh, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (aiBusy) "AI प्रोसेसिंग…" else "AI Background Remove (ऑफलाइन)")
                    }
                    Button(onClick = {
                        try {
                            val source = context.contentResolver.openInputStream(chosenUri!!).use { BitmapFactory.decodeStream(it) }
                            if (source == null) {
                                status = "फोटो पढ़ी नहीं जा सकी।"
                            } else {
                                val targetRatio = 35f / 45f
                                val sourceRatio = source.width.toFloat() / source.height.toFloat()
                                val crop = if (sourceRatio > targetRatio) {
                                    val cropWidth = (source.height * targetRatio).toInt().coerceAtLeast(1)
                                    val cropLeft = ((source.width - cropWidth) * passportCropX).toInt().coerceIn(0, source.width - cropWidth)
                                    Bitmap.createBitmap(source, cropLeft, 0, cropWidth, source.height)
                                } else {
                                    val cropHeight = (source.width / targetRatio).toInt().coerceAtLeast(1)
                                    val cropTop = ((source.height - cropHeight) * passportCropY).toInt().coerceIn(0, source.height - cropHeight)
                                    Bitmap.createBitmap(source, 0, cropTop, source.width, cropHeight)
                                }
                                val doc = PdfDocument()
                                val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
                                val photoW = 99f
                                val photoH = 127.5f
                                val gapX = 12f
                                val gapY = 12f
                                val totalW = 4 * photoW + 3 * gapX
                                val totalH = 5 * photoH + 4 * gapY
                                val startX = (595f - totalW) / 2f
                                val startY = (842f - totalH) / 2f
                                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                                for (row in 0 until 5) for (col in 0 until 4) {
                                    val left = startX + col * (photoW + gapX)
                                    val top = startY + row * (photoH + gapY)
                                    val rect = android.graphics.RectF(left, top, left + photoW, top + photoH)
                                    page.canvas.drawBitmap(crop, null, rect, paint)
                                    paint.style = android.graphics.Paint.Style.STROKE
                                    paint.strokeWidth = 0.7f
                                    page.canvas.drawRect(rect, paint)
                                    paint.style = android.graphics.Paint.Style.FILL
                                }
                                doc.finishPage(page)
                                val output = File(context.cacheDir, "DigitalSaathi_Passport_Photos.pdf")
                                FileOutputStream(output).use { doc.writeTo(it) }
                                doc.close()
                                val outUri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".provider", output)
                                status = "✓ 20 फोटो की A4 PDF तैयार है। Downloads/DigitalSaathi में सेव करके शेयर विकल्प भी खुलेगा। प्रिंट में Actual Size / 100% चुनें।"
                                share(outUri, "application/pdf", "पासपोर्ट फोटो PDF साझा करें")
                            }
                        } catch (e: Exception) {
                            status = "फोटो शीट नहीं बन पाई: ${e.localizedMessage ?: "त्रुटि"}"
                        }
                    }, modifier = Modifier.fillMaxWidth(), enabled = chosenUri != null) { Text("20 फोटो की A4 PDF बनाएँ") }
                }
                Text("नोट: यह सामान्य 35 × 45 mm लेआउट है। किसी आवेदन में अलग फोटो-साइज मांगा हो तो उसी निर्देश का पालन करें।", color = Color.Gray, fontSize = 12.sp)
            }
            "फोटो टूल्स" -> {
                Text("ऑफलाइन फोटो एडिटर: ब्राइटनेस, कॉन्ट्रास्ट, रोटेट, रिसाइज और JPEG क्वालिटी।", color = Color.Gray)
                Button(onClick = { imagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.AddPhotoAlternate, null); Spacer(Modifier.width(8.dp)); Text("फोटो चुनें") }
                if (chosenUri != null) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                            Text("✓ फोटो चुनी गई: ${displayName(chosenUri!!)}", color = Color(0xFF176B35), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            selectedPreview?.let { Image(it.asImageBitmap(), "चुनी गई फोटो का Preview", Modifier.fillMaxWidth().heightIn(max = 240.dp), contentScale = ContentScale.Fit) }
                        }
                    }
                    if (aiBusy || status.contains("AI") || status.contains("मॉडल")) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = if (aiBusy) Color(0xFFE8F1FF) else Color(0xFFEAF7EE))
                        ) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (aiBusy) CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                                else Icon(Icons.Default.Info, null, tint = Navy)
                                Column(Modifier.weight(1f)) {
                                    Text(if (aiBusy) "AI काम चल रहा है" else "AI की स्थिति", color = Navy, fontWeight = FontWeight.Bold)
                                    Text(status, color = Navy, fontSize = 13.sp)
                                    if (aiBusy) Text("ऐप खुला रखें। पहली बार मॉडल डाउनलोड होने में समय लग सकता है।", color = Color.DarkGray, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    Text("AI Photo Enhance और Upscale (पहली बार मॉडल डाउनलोड करने के लिए इंटरनेट चाहिए; उसके बाद ऑफलाइन चलेगा)", color = Navy, fontWeight = FontWeight.Bold)
                    Button(onClick = {
                        val original = selectedPreview
                        if (original == null) status = "पहले फोटो चुनें।"
                        else {
                            aiBusy = true
                            status = "ESRGAN AI मॉडल तैयार/डाउनलोड हो रहा है…"
                            Thread {
                                try {
                                    val maxSide = maxOf(original.width, original.height)
                                    val src = if (maxSide > 500) Bitmap.createScaledBitmap(original, (original.width * 500f / maxSide).toInt().coerceAtLeast(1), (original.height * 500f / maxSide).toInt().coerceAtLeast(1), true) else original
                                    val result = EsrganPhotoAI.upscale(context, src, 2, true)
                                    val file = File(context.cacheDir, "DigitalSaathi_AI_Enhanced.png")
                                    FileOutputStream(file).use { result.compress(Bitmap.CompressFormat.PNG, 100, it) }
                                    Handler(Looper.getMainLooper()).post {
                                        aiBusy = false
                                        status = "AI Photo Enhance तैयार है (2×)।"
                                        val out = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".provider", file)
                                        share(out, "image/png", "AI Photo Enhance")
                                    }
                                } catch (e: Exception) {
                                    Handler(Looper.getMainLooper()).post {
                                        aiBusy = false
                                        status = "AI Enhance नहीं चला: ${e.localizedMessage ?: "मॉडल/इंटरनेट त्रुटि"}"
                                    }
                                }
                            }.start()
                        }
                    }, enabled = chosenUri != null && !aiBusy, modifier = Modifier.fillMaxWidth()) { Text("✨ AI Photo Enhance") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = {
                            val original = selectedPreview
                            if (original != null) {
                                aiBusy = true
                                status = "AI 2× Upscale प्रोसेस हो रहा है…"
                                Thread {
                                    try {
                                        val maxSide = maxOf(original.width, original.height)
                                        val src = if (maxSide > 500) Bitmap.createScaledBitmap(original, (original.width * 500f / maxSide).toInt().coerceAtLeast(1), (original.height * 500f / maxSide).toInt().coerceAtLeast(1), true) else original
                                        val result = EsrganPhotoAI.upscale(context, src, 2, false)
                                        val file = File(context.cacheDir, "DigitalSaathi_AI_2x.png")
                                        FileOutputStream(file).use { result.compress(Bitmap.CompressFormat.PNG, 100, it) }
                                        Handler(Looper.getMainLooper()).post {
                                            aiBusy = false
                                            status = "AI 2× Upscale तैयार है।"
                                            val out = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".provider", file)
                                            share(out, "image/png", "AI 2x Upscale")
                                        }
                                    } catch (e: Exception) {
                                        Handler(Looper.getMainLooper()).post { aiBusy = false; status = "2× Upscale विफल: ${e.localizedMessage ?: "त्रुटि"}" }
                                    }
                                }.start()
                            }
                        }, enabled = chosenUri != null && !aiBusy, modifier = Modifier.weight(1f)) { Text("AI 2×") }
                        OutlinedButton(onClick = {
                            val original = selectedPreview
                            if (original != null) {
                                aiBusy = true
                                status = "AI 4× Upscale प्रोसेस हो रहा है…"
                                Thread {
                                    try {
                                        val maxSide = maxOf(original.width, original.height)
                                        val src = if (maxSide > 500) Bitmap.createScaledBitmap(original, (original.width * 500f / maxSide).toInt().coerceAtLeast(1), (original.height * 500f / maxSide).toInt().coerceAtLeast(1), true) else original
                                        val result = EsrganPhotoAI.upscale(context, src, 4, false)
                                        val file = File(context.cacheDir, "DigitalSaathi_AI_4x.png")
                                        FileOutputStream(file).use { result.compress(Bitmap.CompressFormat.PNG, 100, it) }
                                        Handler(Looper.getMainLooper()).post {
                                            aiBusy = false
                                            status = "AI 4× Upscale तैयार है।"
                                            val out = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".provider", file)
                                            share(out, "image/png", "AI 4x Upscale")
                                        }
                                    } catch (e: Exception) {
                                        Handler(Looper.getMainLooper()).post { aiBusy = false; status = "4× Upscale विफल: ${e.localizedMessage ?: "त्रुटि"}" }
                                    }
                                }.start()
                            }
                        }, enabled = chosenUri != null && !aiBusy, modifier = Modifier.weight(1f)) { Text("AI 4×") }
                    }
                    Text("ब्राइटनेस: ${photoBrightness.toInt()}", color = Navy)
                    Slider(value = photoBrightness, onValueChange = { photoBrightness = it }, valueRange = -100f..100f)
                    Text("कॉन्ट्रास्ट: ${(photoContrast * 100).toInt()}%", color = Navy)
                    Slider(value = photoContrast, onValueChange = { photoContrast = it }, valueRange = 0.5f..2f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { photoRotation = (photoRotation + 90) % 360 }) { Text("90° घुमाएँ") }
                        OutlinedButton(onClick = { photoBrightness = 0f; photoContrast = 1f; photoRotation = 0; resizeWidth = "1200"; jpegQuality = 85f }) { Text("रीसेट") }
                    }
                    OutlinedTextField(resizeWidth, { resizeWidth = it.filter(Char::isDigit).take(5) }, modifier = Modifier.fillMaxWidth(), label = { Text("नई फोटो की चौड़ाई (पिक्सेल)") }, singleLine = true)
                    Text("JPEG गुणवत्ता: ${jpegQuality.toInt()}%", color = Navy)
                    Slider(value = jpegQuality, onValueChange = { jpegQuality = it }, valueRange = 20f..100f)
                    Button(onClick = {
                        try {
                            val source = context.contentResolver.openInputStream(chosenUri!!).use { BitmapFactory.decodeStream(it) }
                            if (source == null) status = "फोटो पढ़ी नहीं जा सकी।" else {
                                val matrix = Matrix().apply { postRotate(photoRotation.toFloat()) }
                                val rotated = if (photoRotation == 0) source else Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
                                val adjusted = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
                                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    val c = photoContrast
                                    val b = photoBrightness * 2.55f
                                    colorFilter = ColorMatrixColorFilter(ColorMatrix(floatArrayOf(
                                        c,0f,0f,0f,b, 0f,c,0f,0f,b, 0f,0f,c,0f,b, 0f,0f,0f,1f,0f
                                    )))
                                }
                                Canvas(adjusted).drawBitmap(rotated, 0f, 0f, paint)
                                val targetW = (resizeWidth.toIntOrNull() ?: adjusted.width).coerceIn(100, 5000)
                                val targetH = (adjusted.height.toFloat() * targetW / adjusted.width).toInt().coerceAtLeast(1)
                                val scaled = Bitmap.createScaledBitmap(adjusted, targetW, targetH, true)
                                val file = File(context.cacheDir, "DigitalSaathi_Edited.jpg")
                                FileOutputStream(file).use { if (!scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality.toInt(), it)) throw IllegalStateException("JPEG सेव नहीं हुई") }
                                val out = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".provider", file)
                                status = "एडिट की गई फोटो तैयार है।"; share(out, "image/jpeg", "एडिट फोटो साझा करें")
                            }
                        } catch (e: Exception) { status = "फोटो तैयार नहीं हुई: ${e.localizedMessage ?: "त्रुटि"}" }
                    }, modifier = Modifier.fillMaxWidth()) { Text("एडिट फोटो सेव/शेयर करें") }
                }
            }
            "QR और बिजनेस" -> {
                Text("अपना टेक्स्ट, मोबाइल नंबर, वेबसाइट या UPI ID लिखकर बिना इंटरनेट QR कोड बनाएँ।", color = Color.Gray)
                OutlinedTextField(qrText, { qrText = it }, Modifier.fillMaxWidth(), label = { Text("QR में डालने वाला टेक्स्ट") }, minLines = 2)
                Button(onClick = {
                    try {
                        if (qrText.isBlank()) status = "पहले QR का टेक्स्ट लिखें।" else {
                            val matrix = QRCodeWriter().encode(qrText, BarcodeFormat.QR_CODE, 720, 720)
                            val bmp = Bitmap.createBitmap(720, 720, Bitmap.Config.ARGB_8888)
                            for (x in 0 until 720) for (y in 0 until 720) bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                            qrBitmap = bmp; status = "QR कोड तैयार है।"
                        }
                    } catch (e: Exception) { status = "QR नहीं बन पाया: ${e.localizedMessage ?: "त्रुटि"}" }
                }, modifier = Modifier.fillMaxWidth()) { Text("ऑफलाइन QR बनाएँ") }
                OutlinedButton(onClick = { qrImagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("फोटो से QR स्कैन करें (ऑफलाइन)") }
                if (decodedQr.isNotBlank()) Text("स्कैन परिणाम: $decodedQr", color = Navy)
                qrBitmap?.let { bmp ->
                    Image(bmp.asImageBitmap(), null, Modifier.fillMaxWidth().height(230.dp), contentScale = ContentScale.Fit)
                    OutlinedButton(onClick = {
                        val out = writeBitmap(bmp, "DigitalSaathi_QR.jpg")
                        share(out, "image/jpeg", "QR साझा करें")
                    }, modifier = Modifier.fillMaxWidth()) { Text("QR शेयर करें") }
                }
            }
            else -> {
                Text("ऑफलाइन हिंदी/अंग्रेज़ी संदेश या आवेदन का टेक्स्ट लिखें, कॉपी करें या शेयर करें।", color = Color.Gray)
                OutlinedTextField(text, { text = it }, modifier = Modifier.fillMaxWidth(), label = { Text("अपना टेक्स्ट लिखें") }, minLines = 5)
                Button(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Digital Saathi", text))
                    status = "टेक्स्ट कॉपी हो गया।"
                }, enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("टेक्स्ट कॉपी करें") }
                OutlinedButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
                    context.startActivity(Intent.createChooser(send, "टेक्स्ट साझा करें"))
                }, enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("टेक्स्ट साझा करें") }
            }
        }
        Text(status, color = Blue, fontSize = 13.sp)
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF2FC))) {
            Text("ऑफलाइन फीचर के लिए इंटरनेट की जरूरत नहीं है। AI आधारित सुविधाएँ अलग ऑनलाइन अपडेट में जोड़ी जाएँगी।", Modifier.padding(14.dp), color = Navy, fontSize = 13.sp)
        }
    }
}

@Composable
fun FormScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("form_saathi", Context.MODE_PRIVATE) }
    var applicant by remember { mutableStateOf(prefs.getString("applicant", "") ?: "") }
    var mobile by remember { mutableStateOf(prefs.getString("mobile", "") ?: "") }
    var email by remember { mutableStateOf(prefs.getString("email", "") ?: "") }
    var application by remember { mutableStateOf(prefs.getString("application", "") ?: "") }
    var address by remember { mutableStateOf(prefs.getString("address", "") ?: "") }
    var notes by remember { mutableStateOf(prefs.getString("notes", "") ?: "") }
    var status by remember { mutableStateOf("जानकारी फोन में सेव रख सकते हैं।") }
    val tasks = listOf("आवेदन की अंतिम तारीख जांचें", "आधिकारिक नोटिफिकेशन पढ़ें", "पहचान पत्र तैयार रखें", "शैक्षणिक प्रमाणपत्र तैयार रखें", "फोटो और हस्ताक्षर तैयार रखें", "फीस और पात्रता जांचें")
    val checked = remember { mutableStateListOf<Boolean>().apply { repeat(tasks.size) { add(prefs.getBoolean("task_$it", false)) } } }
    fun formText() = "आवेदक: $applicant\nमोबाइल: $mobile\nईमेल: $email\nआवेदन: $application\nपता: $address\nनोट्स: $notes\nचेकलिस्ट: ${tasks.mapIndexedNotNull { i, t -> if (checked[i]) t else null }.joinToString(", ")}"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Form Saathi", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Navy)
        Text("अपनी सामान्य आवेदन जानकारी भरें, फोन में सेव करें और कॉपी/शेयर करें।", color = Color.Gray)
        OutlinedTextField(applicant, { applicant = it }, Modifier.fillMaxWidth(), label = { Text("पूरा नाम") }, singleLine = true)
        OutlinedTextField(mobile, { mobile = it.filter(Char::isDigit).take(10) }, Modifier.fillMaxWidth(), label = { Text("मोबाइल नंबर") }, singleLine = true)
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("ईमेल") }, singleLine = true)
        OutlinedTextField(application, { application = it }, Modifier.fillMaxWidth(), label = { Text("किस योजना/भर्ती/फॉर्म के लिए") }, singleLine = true)
        OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("पता") }, minLines = 2)
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("अन्य जानकारी / नोट्स") }, minLines = 2)
        Button(onClick = {
            prefs.edit().putString("applicant", applicant).putString("mobile", mobile).putString("email", email)
                .putString("application", application).putString("address", address).putString("notes", notes).apply()
            status = "जानकारी इस फोन में सेव हो गई।"
        }, modifier = Modifier.fillMaxWidth()) { Text("जानकारी सेव करें") }
        OutlinedButton(onClick = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Digital Saathi Form", formText()))
            status = "फॉर्म की जानकारी कॉपी हो गई।"
        }, modifier = Modifier.fillMaxWidth()) { Text("जानकारी कॉपी करें") }
        OutlinedButton(onClick = {
            val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, formText()) }
            context.startActivity(Intent.createChooser(send, "फॉर्म जानकारी साझा करें"))
        }, modifier = Modifier.fillMaxWidth()) { Text("जानकारी शेयर करें") }
        Text(status, color = Blue, fontSize = 13.sp)
        Divider()
        Text("आवेदन चेकलिस्ट", fontWeight = FontWeight.Bold, color = Navy)
        tasks.forEachIndexed { i, task ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked[i], { value -> checked[i] = value; prefs.edit().putBoolean("task_$i", value).apply() })
                Text(task, fontSize = 14.sp)
            }
        }
        Text("${checked.count { it }} / ${tasks.size} काम पूरे", color = Blue, fontWeight = FontWeight.Bold)
        Text("ध्यान दें: यह फॉर्म विवरण तैयार/सेव करता है; सरकारी पोर्टल पर अपने-आप जमा नहीं करता। संवेदनशील पहचान/बैंक जानकारी यहाँ न भरें।", fontSize = 12.sp, color = Color.Gray)
    }
}

@Composable
fun ExamScreen() {
    val questions = listOf(
        "भारत का संविधान कब लागू हुआ?" to listOf("15 अगस्त 1947", "26 जनवरी 1950", "2 अक्टूबर 1950", "26 नवंबर 1949"),
        "हरियाणा राज्य का गठन कब हुआ?" to listOf("1 नवंबर 1966", "1 जनवरी 1965", "15 अगस्त 1947", "26 जनवरी 1950"),
        "भारत की राजधानी कौन-सी है?" to listOf("मुंबई", "जयपुर", "नई दिल्ली", "लखनऊ"),
        "भारत का राष्ट्रीय पशु कौन है?" to listOf("शेर", "बाघ", "हाथी", "हिरण"),
        "भारत का राष्ट्रीय पक्षी कौन है?" to listOf("तोता", "कबूतर", "मोर", "हंस"),
        "लोकसभा का सामान्य कार्यकाल कितना है?" to listOf("4 वर्ष", "5 वर्ष", "6 वर्ष", "7 वर्ष"),
        "भारत में गणतंत्र दिवस कब मनाया जाता है?" to listOf("15 अगस्त", "26 जनवरी", "2 अक्टूबर", "14 नवंबर"),
        "हरियाणा की राजधानी क्या है?" to listOf("गुरुग्राम", "रोहतक", "चंडीगढ़", "हिसार"),
        "भारत की मुद्रा क्या है?" to listOf("डॉलर", "रुपया", "टका", "येन"),
        "सौरमंडल का सबसे बड़ा ग्रह कौन-सा है?" to listOf("मंगल", "पृथ्वी", "बृहस्पति", "शुक्र"),
        "पानी का रासायनिक सूत्र क्या है?" to listOf("CO2", "H2O", "O2", "NaCl"),
        "कंप्यूटर का मस्तिष्क किसे कहते हैं?" to listOf("RAM", "CPU", "Monitor", "Keyboard"),
        "भारत के प्रथम प्रधानमंत्री कौन थे?" to listOf("महात्मा गांधी", "जवाहरलाल नेहरू", "सरदार पटेल", "डॉ. राजेंद्र प्रसाद"),
        "ताजमहल किस शहर में है?" to listOf("दिल्ली", "जयपुर", "आगरा", "लखनऊ"),
        "विश्व पर्यावरण दिवस कब है?" to listOf("5 जून", "1 मई", "10 दिसंबर", "22 अप्रैल"),
        "हरियाणा का प्रसिद्ध लोकनृत्य कौन-सा है?" to listOf("गरबा", "घूमर", "धमाल", "भांगड़ा"),
        "भारत का राष्ट्रीय फूल कौन-सा है?" to listOf("गुलाब", "कमल", "गेंदा", "चमेली"),
        "मानव शरीर में रक्त पंप कौन करता है?" to listOf("फेफड़े", "गुर्दे", "हृदय", "यकृत"),
        "किस ग्रह को लाल ग्रह कहते हैं?" to listOf("शुक्र", "मंगल", "शनि", "बुध"),
        "भारत का स्वतंत्रता दिवस कब है?" to listOf("26 जनवरी", "15 अगस्त", "2 अक्टूबर", "14 अप्रैल")
    )
    val answers = listOf(1, 0, 2, 1, 2, 1, 1, 2, 1, 2, 1, 1, 1, 2, 0, 2, 1, 2, 1, 1)
    var index by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(-1) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Exam Saathi", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Navy)
        Text("सामान्य ज्ञान • छोटा अभ्यास टेस्ट", color = Color.Gray)
        if (finished) {
            Text("टेस्ट पूरा हुआ!", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Navy)
            Text("आपका स्कोर: $score / ${questions.size}", fontSize = 20.sp, color = Blue)
            Button(onClick = { index = 0; selected = -1; score = 0; finished = false }) { Text("दोबारा टेस्ट दें") }
        } else {
            LinearProgressIndicator(progress = { (index + 1).toFloat() / questions.size }, modifier = Modifier.fillMaxWidth())
            Text("प्रश्न ${index + 1} / ${questions.size}", color = Blue, fontWeight = FontWeight.Bold)
            Text(questions[index].first, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Navy)
            questions[index].second.forEachIndexed { i, option ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { selected = i },
                    colors = CardDefaults.cardColors(containerColor = if (selected == i) Color(0xFFDCEBFF) else Color.White)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected == i, { selected = i })
                        Text(option)
                    }
                }
            }
            Button(
                onClick = {
                    if (selected == answers[index]) score++
                    if (index == questions.lastIndex) finished = true else { index++; selected = -1 }
                },
                enabled = selected >= 0,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (index == questions.lastIndex) "परिणाम देखें" else "अगला प्रश्न") }
        }
        Text("20 सामान्य ज्ञान अभ्यास प्रश्न • यह अभ्यास सेट है, आधिकारिक परीक्षा प्रश्नपत्र नहीं।", color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
fun ProfileScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Digital Saathi", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Navy)
        Text("Version 1.8 • All-in-One • Offline First", color = Blue)
        Text("ऐप में PDF, फोटो, पासपोर्ट फोटो शीट, QR, फॉर्म, क्विज़ और टेक्स्ट टूल्स शामिल हैं। मुख्य टूल्स फोन पर ऑफलाइन चलते हैं।", color = Color.Gray)
    }
}
