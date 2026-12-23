package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.Formatters
import com.example.core.LocalStrings
import com.example.data.local.ProductEntity
import com.example.ui.components.EmptyListPlaceholder
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimSubScreenTopBar
import com.example.ui.theme.LocalHakimColors
import com.example.ui.theme.MonoNumberFamily
import com.example.ui.viewmodel.ShopViewModel
import com.example.utils.BarcodeUtils
import com.example.utils.ParsedVoiceTransaction
import com.example.utils.PdfAndCsvGenerator
import com.example.utils.SoundEffectHelper
import com.example.utils.VoiceAccountingParser
import com.example.utils.VoiceTransactionType
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalGetImage::class)
@Composable
fun BarcodeScannerDialog(
    onScanned: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var manualBarcode by remember { mutableStateOf("") }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = hakimColors.royalRed)
                Spacer(Modifier.width(8.dp))
                Text(strings.scanBarcode)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasCameraPermission) {
                    val scannedAlready = remember { AtomicBoolean(false) }
                    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
                    val scanner = remember { BarcodeScanning.getClient() }

                    DisposableEffect(Unit) {
                        onDispose {
                            analysisExecutor.shutdown()
                            scanner.close()
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center,
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    try {
                                        val provider = cameraProviderFuture.get()
                                        val preview = Preview.Builder().build().also {
                                            it.surfaceProvider = previewView.surfaceProvider
                                        }
                                        val analysis = ImageAnalysis.Builder()
                                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                            .build()
                                        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                            val mediaImage = imageProxy.image
                                            if (mediaImage != null && !scannedAlready.get()) {
                                                val input = InputImage.fromMediaImage(
                                                    mediaImage,
                                                    imageProxy.imageInfo.rotationDegrees,
                                                )
                                                scanner.process(input)
                                                    .addOnSuccessListener { barcodes ->
                                                        val value = barcodes.firstOrNull()?.rawValue
                                                        if (!value.isNullOrBlank() &&
                                                            scannedAlready.compareAndSet(false, true)
                                                        ) {
                                                            SoundEffectHelper.playBarcodeBeep(ctx, enabled = true)
                                                            onScanned(value)
                                                        }
                                                    }
                                                    .addOnCompleteListener {
                                                        imageProxy.close()
                                                    }
                                            } else {
                                                imageProxy.close()
                                            }
                                        }
                                        provider.unbindAll()
                                        provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            analysis,
                                        )
                                    } catch (e: Exception) {
                                        cameraError = e.localizedMessage ?: "Camera unavailable"
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    cameraError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = hakimColors.royalRed)
                    }
                } else {
                    HakimCard(containerColor = hakimColors.navySoft) {
                        Text(
                            text = if (strings.langCode == "bn") {
                                "ক্যামেরা দিয়ে বারকোড স্ক্যান করতে অনুমতি দিন অথবা নিচে কোড লিখুন।"
                            } else {
                                "Grant camera permission to scan barcodes, or enter code manually below."
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier.testTag("grant_camera_btn"),
                        ) {
                            Text(if (strings.langCode == "bn") "ক্যামেরা অনুমতি দিন" else "Allow Camera")
                        }
                    }
                }

                OutlinedTextField(
                    value = manualBarcode,
                    onValueChange = { manualBarcode = it },
                    label = { Text(if (strings.langCode == "bn") "ম্যানুয়াল বারকোড লিখুন" else "Manual Barcode Entry") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_barcode_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val code = manualBarcode.trim()
                    if (code.isNotBlank()) onScanned(code)
                },
                enabled = manualBarcode.isNotBlank(),
                modifier = Modifier.testTag("manual_barcode_submit"),
            ) {
                Text(strings.confirm)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

@Composable
fun BarcodeCenterScreen(
    shopViewModel: ShopViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val products by shopViewModel.products.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }
    var previewCode by remember { mutableStateOf(BarcodeUtils.generateUniqueEan13()) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    val filtered = remember(products, query) {
        if (query.isBlank()) products
        else products.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.barcode.contains(query, ignoreCase = true) ||
                it.code.contains(query, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            HakimSubScreenTopBar(
                title = strings.barcodeCenterTitle,
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = { showScanner = true },
                        modifier = Modifier.testTag("barcode_studio_scan_btn"),
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = strings.scanBarcode, tint = hakimColors.royalRed)
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HakimCard(containerColor = hakimColors.navySoft) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (strings.langCode == "bn") "EAN-13 ও Code-128 জেনারেটর" else "EAN-13 & Code-128 Generator",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        OutlinedButton(
                            onClick = { previewCode = BarcodeUtils.generateUniqueEan13() },
                            modifier = Modifier.testTag("gen_new_ean_btn"),
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.generateBarcode)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val bmp = remember(previewCode) { BarcodeUtils.generateBarcodeBitmap(previewCode, 520, 140) }
                    if (bmp != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = previewCode,
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = previewCode,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoNumberFamily),
                                    color = Color.Black,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val target = products.filter { it.id in selectedIds }.ifEmpty { filtered }
                                if (target.isEmpty()) {
                                    shopViewModel.showToast("Add products first to print barcode labels")
                                } else {
                                    val file = BarcodeUtils.generateBarcodeLabelPdf(context, target)
                                    PdfAndCsvGenerator.printPdfFile(context, file, "HakimBarcodeLabels")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("print_labels_btn"),
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (strings.langCode == "bn") "লেবেল প্রিন্ট" else "Print Labels")
                        }
                        OutlinedButton(
                            onClick = {
                                val target = products.filter { it.id in selectedIds }.ifEmpty { filtered }
                                if (target.isEmpty()) {
                                    shopViewModel.showToast("Add products first to export labels")
                                } else {
                                    val file = BarcodeUtils.generateBarcodeLabelPdf(context, target)
                                    PdfAndCsvGenerator.shareFile(context, file, "application/pdf", "Share Barcode Labels")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_labels_btn"),
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF")
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.searchProductOrBarcode) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("barcode_search_input"),
                )
            }

            if (filtered.isEmpty()) {
                item { EmptyListPlaceholder(Icons.Default.QrCode2, strings.noDataYet) }
            } else {
                items(filtered, key = { it.id }) { p ->
                    val isSelected = p.id in selectedIds
                    BarcodeProductRow(
                        product = p,
                        selected = isSelected,
                        onToggleSelect = {
                            selectedIds = if (isSelected) selectedIds - p.id else selectedIds + p.id
                            val code = p.barcode.ifBlank { p.code }
                            if (code.isNotBlank()) previewCode = code
                        },
                        onAssignUniqueBarcode = {
                            val newCode = BarcodeUtils.generateUniqueEan13()
                            shopViewModel.saveProduct(p.copy(barcode = newCode), isNew = false)
                            previewCode = newCode
                        },
                    )
                }
            }
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            onScanned = { scanned ->
                showScanner = false
                query = scanned
                previewCode = scanned
            },
            onDismiss = { showScanner = false },
        )
    }
}

@Composable
private fun BarcodeProductRow(
    product: ProductEntity,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onAssignUniqueBarcode: () -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val code = product.barcode.ifBlank { product.code.ifBlank { product.id.take(10) } }
    HakimCard(
        onClick = onToggleSelect,
        containerColor = if (selected) hakimColors.navySoft else MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(product.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${strings.barcode}: $code | ${Formatters.currency(product.sellingPrice)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoNumberFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (product.barcode.isBlank()) {
                OutlinedButton(onClick = onAssignUniqueBarcode) {
                    Text(strings.generateBarcode)
                }
            } else if (selected) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = hakimColors.navyBlue)
            }
        }
    }
}

@Composable
fun VoiceAccountingScreen(
    shopViewModel: ShopViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current

    var speechLang by remember { mutableStateOf(if (strings.langCode == "bn") "bn-BD" else "en-US") }
    var spokenText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var parsedPreview by remember { mutableStateOf<ParsedVoiceTransaction?>(null) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    DisposableEffect(recognizer) {
        onDispose {
            recognizer?.destroy()
        }
    }

    fun startSpeechCapture() {
        if (recognizer == null) {
            statusMessage = if (strings.langCode == "bn") {
                "এই ডিভাইসে ভয়েস রিকগনিশন সেবা নেই — নিচে টেক্সট লিখে বিশ্লেষণ করুন।"
            } else {
                "Speech service unavailable on this device — type entry below to parse."
            }
            return
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                statusMessage = if (strings.langCode == "bn") "শুনছি... কথা বলুন" else "Listening..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                statusMessage = if (strings.langCode == "bn") "ভয়েস বোঝা যায়নি — আবার চেষ্টা করুন বা নিচে লিখুন" else "Voice error ($error) — try again or type below"
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (text.isNotBlank()) {
                    spokenText = text
                    parsedPreview = VoiceAccountingParser.parse(text)
                    showConfirmDialog = true
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) spokenText = partial
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLang)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer.startListening(intent)
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) startSpeechCapture()
    }

    Scaffold(
        topBar = { HakimSubScreenTopBar(title = strings.voiceAccountingTitle, onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                HakimCard(containerColor = hakimColors.navySoft) {
                    Text(
                        text = if (strings.langCode == "bn") "বাংলা ও ইংরেজি ভয়েস হিসাব" else "Bengali & English Voice Accounting",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (strings.langCode == "bn") {
                            "উদাহরণ: \"আজ ৫০০ টাকা বিক্রি হয়েছে\", \"করিম ৫০০ টাকা পরিশোধ করেছে\", \"দোকান ভাড়া ৫০০০ টাকা খরচ\""
                        } else {
                            "Examples: \"Sold 2 pcs Rice 500 taka\", \"Karim paid 1000 taka\", \"Shop rent expense 5000 taka\""
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = speechLang == "bn-BD",
                            onClick = { speechLang = "bn-BD" },
                            label = { Text("বাংলা (bn-BD)") },
                        )
                        FilterChip(
                            selected = speechLang == "en-US",
                            onClick = { speechLang = "en-US" },
                            label = { Text("English (en-US)") },
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Button(
                            onClick = {
                                if (isListening) {
                                    recognizer?.stopListening()
                                    isListening = false
                                } else if (hasAudioPermission) {
                                    startSpeechCapture()
                                } else {
                                    audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isListening) hakimColors.royalRed else hakimColors.navyBlue,
                            ),
                            modifier = Modifier
                                .size(88.dp)
                                .testTag("voice_mic_btn"),
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = strings.voiceEntry,
                                modifier = Modifier.size(36.dp),
                                tint = Color.White,
                            )
                        }
                    }
                    statusMessage?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = hakimColors.royalRed)
                    }
                }
            }

            item {
                HakimCard {
                    Text(
                        text = if (strings.langCode == "bn") "ভয়েস টেক্সট বা সরাসরি লিখুন" else "Spoken / Manual Entry Text",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = spokenText,
                        onValueChange = {
                            spokenText = it
                            parsedPreview = if (it.isNotBlank()) VoiceAccountingParser.parse(it) else null
                        },
                        label = { Text(if (strings.langCode == "bn") "হিসাব লিখুন বা বলুন" else "Speak or type transaction") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_text_input"),
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (spokenText.isNotBlank()) {
                                parsedPreview = VoiceAccountingParser.parse(spokenText)
                                showConfirmDialog = true
                            }
                        },
                        enabled = spokenText.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_parse_btn"),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.langCode == "bn") "হিসাব বিশ্লেষণ ও নিশ্চিত করুন" else "Parse & Confirm Entry")
                    }
                }
            }

            parsedPreview?.let { parsed ->
                item {
                    HakimCard(containerColor = hakimColors.successSoft) {
                        Text(
                            text = if (strings.langCode == "bn") "শনাক্তকৃত হিসাব" else "Detected Entry",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Type: ${parsed.type.name}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Amount: ${Formatters.currency(parsed.amount)} | Qty: ${Formatters.number(parsed.quantity)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoNumberFamily),
                        )
                        if (parsed.partyOrItemName.isNotBlank()) {
                            Text("Party / Item: ${parsed.partyOrItemName}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (showConfirmDialog && parsedPreview != null) {
        val p = parsedPreview!!
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text(if (strings.langCode == "bn") "ভয়েস এন্ট্রি নিশ্চিত করুন" else "Confirm Voice Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("\"${p.rawText}\"", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Type: ${p.type.name}")
                    Text("Amount: ${Formatters.currency(p.amount)}")
                    Text("Quantity: ${Formatters.number(p.quantity)}")
                    if (p.partyOrItemName.isNotBlank()) Text("Party / Item: ${p.partyOrItemName}")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VoiceTransactionType.entries.forEach { t ->
                            FilterChip(
                                selected = p.type == t,
                                onClick = { parsedPreview = p.copy(type = t) },
                                label = { Text(t.name.take(4)) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        shopViewModel.saveVoiceTransaction(parsedPreview!!)
                        showConfirmDialog = false
                        spokenText = ""
                        parsedPreview = null
                    },
                    modifier = Modifier.testTag("confirm_voice_save_btn"),
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text(strings.cancel) }
            },
        )
    }
}
