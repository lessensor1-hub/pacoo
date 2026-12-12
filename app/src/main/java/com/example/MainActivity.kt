package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.util.Log
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.ai.FirebaseStefanoAiRepository
import com.example.ai.FirebaseVisualLensRepository
import com.example.ai.StefanoAiRepository
import com.example.ai.StefanoChatTurn
import com.example.ai.VisualLensRepository
import com.example.ai.configureAppCheck
import com.example.data.DeviceLocationHelper
import com.example.ui.theme.PacooTheme
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "MainActivity"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        // STEP 2: Clear stale/unsigned Chromium variations seed cache before WebView init
        clearStaleWebViewVariationSeeds()

        // STEP 3: Initialize UI
        enableEdgeToEdge()
        setContent {
            PacooTheme {
                PacooStandalonePwaHost()
            }
        }
    }

    private fun clearStaleWebViewVariationSeeds() {
        runCatching {
            val webViewDir = getDir("webview", Context.MODE_PRIVATE)
            listOf("variations_seed", "variations_seed_new", "variations_stamp").forEach { name ->
                val seedFile = File(webViewDir, name)
                if (seedFile.exists() && seedFile.isFile) {
                    seedFile.delete()
                }
            }
        }
    }
}

private class PacooAndroidBridge(
    private val onRequestLocation: (Boolean) -> Unit,
    private val onAskStefano: (String, String, String) -> Unit,
    private val onOpenExternalUrl: (String) -> Unit,
    private val onStartVisualSearch: (String, String) -> Unit,
    private val onPrintHtmlDocument: (String, String) -> Unit,
    private val onAutoFillProductFromPhoto: (String, String) -> Unit,
    private val onStartMerchantAiCapture: (String, String) -> Unit,
    private val onGetLiveCodeStatsJson: () -> String,
    private val onExportBackupZip: (String, String, String, String, String) -> Unit,
    private val onExportSiteHtmlBackup: (String) -> Unit
) {
    @JavascriptInterface
    fun requestLocation(withFeedback: Boolean) {
        onRequestLocation(withFeedback)
    }

    @JavascriptInterface
    fun askStefano(requestId: String, message: String, historyJson: String) {
        onAskStefano(requestId, message, historyJson)
    }

    @JavascriptInterface
    fun openExternalUrl(url: String) {
        onOpenExternalUrl(url)
    }

    @JavascriptInterface
    fun startVisualSearch(source: String, languageCode: String) {
        onStartVisualSearch(source, languageCode)
    }

    @JavascriptInterface
    fun printHtmlDocument(jobName: String, htmlDocument: String) {
        onPrintHtmlDocument(jobName, htmlDocument)
    }

    @JavascriptInterface
    fun autoFillProductFromPhoto(imageDataUrl: String, languageCode: String) {
        onAutoFillProductFromPhoto(imageDataUrl, languageCode)
    }

    @JavascriptInterface
    fun startMerchantAiCapture(source: String, languageCode: String) {
        onStartMerchantAiCapture(source, languageCode)
    }

    @JavascriptInterface
    fun getLiveCodeStatsJson(): String = onGetLiveCodeStatsJson()

    @JavascriptInterface
    fun exportBackupZip(
        fileName: String,
        masterPromptText: String,
        promptLogText: String,
        stateJson: String,
        readmeText: String
    ) {
        onExportBackupZip(fileName, masterPromptText, promptLogText, stateJson, readmeText)
    }

    @JavascriptInterface
    fun exportSiteHtmlBackup(fileName: String) {
        onExportSiteHtmlBackup(fileName)
    }

    @JavascriptInterface
    fun isGeminiLive(): Boolean = true
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PacooStandalonePwaHost() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stefanoRepository: StefanoAiRepository = remember { FirebaseStefanoAiRepository() }
    val visualLensRepository: VisualLensRepository = remember { FirebaseVisualLensRepository() }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var printWebViewRef by remember { mutableStateOf<WebView?>(null) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var pendingGeoPrompt by remember { mutableStateOf<Pair<String, GeolocationPermissions.Callback>?>(null) }
    var pendingNativeLocFeedback by remember { mutableStateOf<Boolean?>(null) }
    var stopLiveLocationUpdates by remember { mutableStateOf<(() -> Unit)?>(null) }
    var lastGeocodedGeo by remember { mutableStateOf<Triple<Double, Double, String?>?>(null) }
    var pendingLensPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingLensTempFile by remember { mutableStateOf<File?>(null) }
    var pendingLensLanguage by remember { mutableStateOf("it") }
    var pendingCapturePurpose by remember { mutableStateOf("lens") }
    var pendingBackupBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingBackupFileName by remember { mutableStateOf("pacoo-backup.zip") }

    suspend fun resolveCachedCountry(lat: Double, lng: Double): String? {
        val cached = lastGeocodedGeo
        if (cached != null && DeviceLocationHelper.distanceKm(cached.first, cached.second, lat, lng) < 5.0) {
            return cached.third
        }
        val code = DeviceLocationHelper.resolveCountryCode(context, lat, lng)
        lastGeocodedGeo = Triple(lat, lng, code)
        return code
    }

    val startLiveLocationStream: () -> Unit = {
        if (stopLiveLocationUpdates == null && DeviceLocationHelper.hasLocationPermission(context)) {
            stopLiveLocationUpdates = DeviceLocationHelper.startLiveLocationUpdates(
                context = context,
                minTimeMs = 8_000L,
                minDistanceM = 25f
            ) { point ->
                scope.launch {
                    val countryCode = resolveCachedCountry(point.lat, point.lng)
                    val safeCountry = if (countryCode != null) JSONObject.quote(countryCode) else "null"
                    val wv = webViewRef ?: return@launch
                    wv.post {
                        wv.evaluateJavascript(
                            "window.pacooSetDeviceLocation && window.pacooSetDeviceLocation(${point.lat}, ${point.lng}, ${point.accuracyMeters}, false, true, $safeCountry)",
                            null
                        )
                    }
                }
            }
        }
    }

    val deliverNativeLocation: (Boolean) -> Unit = { withFeedback ->
        startLiveLocationStream()
        scope.launch {
            val point = DeviceLocationHelper.fetchCurrentLocation(context)
            val wv = webViewRef ?: return@launch
            if (point != null) {
                val countryCode = resolveCachedCountry(point.lat, point.lng)
                val safeCountry = if (countryCode != null) JSONObject.quote(countryCode) else "null"
                wv.evaluateJavascript(
                    "window.pacooSetDeviceLocation && window.pacooSetDeviceLocation(${point.lat}, ${point.lng}, ${point.accuracyMeters}, $withFeedback, false, $safeCountry)",
                    null
                )
            } else {
                wv.evaluateJavascript(
                    "window.pacooLocationUnavailable && window.pacooLocationUnavailable($withFeedback)",
                    null
                )
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        pendingGeoPrompt?.let { (origin, callback) ->
            callback.invoke(origin, granted, false)
            pendingGeoPrompt = null
        }

        val pendingFeedback = pendingNativeLocFeedback
        if (pendingFeedback != null) {
            pendingNativeLocFeedback = null
            if (granted) {
                deliverNativeLocation(pendingFeedback)
            } else {
                webViewRef?.evaluateJavascript(
                    "window.pacooLocationUnavailable && window.pacooLocationUnavailable($pendingFeedback)",
                    null
                )
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        callback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
    }

    val analyzeMerchantAutoFillBitmap: (Bitmap, String, String?, Int, Int) -> Unit = { bitmap, lang, compressedDataUrl, origBytes, compBytes ->
        scope.launch {
            val wv = webViewRef
            try {
                if (compressedDataUrl != null) {
                    val photoMeta = JSONObject().apply {
                        put("dataUrl", compressedDataUrl)
                        put("originalBytes", origBytes)
                        put("compressedBytes", compBytes)
                        put("width", bitmap.width)
                        put("height", bitmap.height)
                        put("formatLabel", "WebP")
                    }.toString()
                    val safePhotoMeta = JSONObject.quote(photoMeta)
                    wv?.post {
                        wv.evaluateJavascript("window.pacooMerchantAiPhotoReady && window.pacooMerchantAiPhotoReady($safePhotoMeta)", null)
                    }
                }
                val draft = visualLensRepository.generateMerchantProductDraft(bitmap, lang)
                val safeJson = JSONObject.quote(draft.toJsonString())
                wv?.post {
                    wv.evaluateJavascript("window.pacooMerchantAiFillResult && window.pacooMerchantAiFillResult($safeJson)", null)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Merchant AI auto-fill timed out", e)
                val err = JSONObject.quote("Tempo scaduto durante l'auto-compilazione AI. Riprova tra qualche istante.")
                wv?.post {
                    wv.evaluateJavascript("window.pacooMerchantAiFillError && window.pacooMerchantAiFillError($err)", null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Merchant AI auto-fill failed", e)
                val err = JSONObject.quote(e.localizedMessage ?: "Errore durante il riconoscimento AI della foto.")
                wv?.post {
                    wv.evaluateJavascript("window.pacooMerchantAiFillError && window.pacooMerchantAiFillError($err)", null)
                }
            }
        }
    }

    val analyzeLensPhotoUri: (Uri, File?) -> Unit = { imageUri, tempFile ->
        val lang = pendingLensLanguage
        val purpose = pendingCapturePurpose
        scope.launch {
            val wv = webViewRef
            try {
                if (purpose == "merchant_autofill") {
                    val prepared = withContext(Dispatchers.IO) {
                        val origSize = runCatching {
                            context.contentResolver.openAssetFileDescriptor(imageUri, "r")?.use { it.length.toInt() } ?: 0
                        }.getOrDefault(0)
                        val scaled = decodeScaledBitmap(context, imageUri, 800)
                        val encoded = scaled?.let { encodeCompressedProductDataUrl(it, 80_000) }
                        Triple(scaled, encoded, origSize)
                    }
                    val bitmap = prepared.first
                    val encoded = prepared.second
                    val origBytes = if (prepared.third > 0) prepared.third else (encoded?.second ?: 0)
                    if (bitmap == null || encoded == null) {
                        val err = JSONObject.quote("Impossibile leggere la foto selezionata. Riprova con un'altra immagine.")
                        wv?.post {
                            wv.evaluateJavascript("window.pacooMerchantAiFillError && window.pacooMerchantAiFillError($err)", null)
                        }
                        return@launch
                    }
                    analyzeMerchantAutoFillBitmap(bitmap, lang, encoded.first, origBytes, encoded.second)
                    return@launch
                }

                val decoded = withContext(Dispatchers.IO) {
                    val fullBitmap = decodeScaledBitmap(context, imageUri, 1024)
                    val previewUrl = fullBitmap?.let { encodePreviewDataUrl(it, 480) }
                    fullBitmap to previewUrl
                }
                val bitmap = decoded.first
                val previewUrl = decoded.second
                if (bitmap == null) {
                    val err = JSONObject.quote("Impossibile leggere l'immagine acquisita. Riprova con un'altra foto.")
                    wv?.post {
                        wv.evaluateJavascript("window.pacooLensError && window.pacooLensError($err)", null)
                    }
                    return@launch
                }
                if (previewUrl != null) {
                    val safePreview = JSONObject.quote(previewUrl)
                    wv?.post {
                        wv.evaluateJavascript("window.pacooLensPreview && window.pacooLensPreview($safePreview)", null)
                    }
                }
                val result = visualLensRepository.analyzeProductPhoto(bitmap, lang)
                val safeJson = JSONObject.quote(result.toJsonString())
                wv?.post {
                    wv.evaluateJavascript("window.pacooLensResult && window.pacooLensResult($safeJson)", null)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "PACOO Lens analysis timed out", e)
                val err = JSONObject.quote("Tempo scaduto nell'analisi visiva AI. Riprova tra qualche istante.")
                wv?.post {
                    wv.evaluateJavascript("window.pacooLensError && window.pacooLensError($err)", null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PACOO Lens analysis failed", e)
                val err = JSONObject.quote(e.localizedMessage ?: "Errore durante l'analisi della foto.")
                wv?.post {
                    wv.evaluateJavascript("window.pacooLensError && window.pacooLensError($err)", null)
                }
            } finally {
                tempFile?.let { runCatching { it.delete() } }
            }
        }
    }

    val lensCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        val uri = pendingLensPhotoUri
        val file = pendingLensTempFile
        pendingLensPhotoUri = null
        pendingLensTempFile = null
        if (saved && uri != null) {
            analyzeLensPhotoUri(uri, file)
        } else {
            file?.let { runCatching { it.delete() } }
            val fn = if (pendingCapturePurpose == "merchant_autofill") "pacooMerchantAiCancelled" else "pacooLensCancelled"
            webViewRef?.post {
                webViewRef?.evaluateJavascript("window.$fn && window.$fn()", null)
            }
        }
    }

    val launchLensCameraCapture: () -> Unit = {
        runCatching {
            val dir = File(context.cacheDir, "lens_captures").apply { mkdirs() }
            val tempFile = File.createTempFile("pacoo_lens_", ".jpg", dir)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
            pendingLensTempFile = tempFile
            pendingLensPhotoUri = uri
            lensCameraLauncher.launch(uri)
        }.onFailure { err ->
            Log.e(TAG, "Failed to launch camera", err)
            val msg = JSONObject.quote("Fotocamera non disponibile su questo dispositivo. Puoi comunque scegliere una foto dalla galleria.")
            val fn = if (pendingCapturePurpose == "merchant_autofill") "pacooMerchantAiFillError" else "pacooLensError"
            webViewRef?.post {
                webViewRef?.evaluateJavascript("window.$fn && window.$fn($msg)", null)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchLensCameraCapture()
        } else {
            val msg = JSONObject.quote("Permesso fotocamera negato. Abilitalo dalle impostazioni oppure carica una foto dalla galleria.")
            val fn = if (pendingCapturePurpose == "merchant_autofill") "pacooMerchantAiFillError" else "pacooLensError"
            webViewRef?.post {
                webViewRef?.evaluateJavascript("window.$fn && window.$fn($msg)", null)
            }
        }
    }

    val lensGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            analyzeLensPhotoUri(uri, null)
        } else {
            val fn = if (pendingCapturePurpose == "merchant_autofill") "pacooMerchantAiCancelled" else "pacooLensCancelled"
            webViewRef?.post {
                webViewRef?.evaluateJavascript("window.$fn && window.$fn()", null)
            }
        }
    }

    val saveBackupZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val bytes = pendingBackupBytes
        val savedName = pendingBackupFileName
        pendingBackupBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(bytes)
                            out.flush()
                        } ?: error("OutputStream non disponibile")
                        true
                    }.getOrElse { err ->
                        Log.e(TAG, "Failed writing backup ZIP", err)
                        false
                    }
                }
                val msg = JSONObject.quote(
                    if (ok) "📦 Backup ZIP \"$savedName\" salvato con successo!"
                    else "Errore durante il salvataggio del file ZIP."
                )
                webViewRef?.post {
                    webViewRef?.evaluateJavascript("window.pacooBackupZipResult && window.pacooBackupZipResult($ok, $msg)", null)
                }
            }
        } else {
            val msg = JSONObject.quote("Salvataggio backup ZIP annullato.")
            webViewRef?.post {
                webViewRef?.evaluateJavascript("window.pacooBackupZipResult && window.pacooBackupZipResult(false, $msg)", null)
            }
        }
    }

    val saveBackupHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val bytes = pendingBackupBytes
        val savedName = pendingBackupFileName
        pendingBackupBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(bytes)
                            out.flush()
                        } ?: error("OutputStream non disponibile")
                        true
                    }.getOrElse { err ->
                        Log.e(TAG, "Failed writing backup HTML", err)
                        false
                    }
                }
                val msg = JSONObject.quote(
                    if (ok) "📄 File \"$savedName\" salvato con successo!"
                    else "Errore durante il salvataggio di index.html."
                )
                webViewRef?.post {
                    webViewRef?.evaluateJavascript("window.pacooBackupZipResult && window.pacooBackupZipResult($ok, $msg)", null)
                }
            }
        } else {
            val msg = JSONObject.quote("Salvataggio file HTML annullato.")
            webViewRef?.post {
                webViewRef?.evaluateJavascript("window.pacooBackupZipResult && window.pacooBackupZipResult(false, $msg)", null)
            }
        }
    }

    val htmlContent = remember(context) {
        runCatching {
            val rawHtml = context.assets.open("index.html").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val logoDataUri = runCatching {
                val bytes = context.assets.open("pacoo_logo.jpg").use { it.readBytes() }
                "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
            }.getOrNull()
            if (logoDataUri != null) rawHtml.replace("./pacoo_logo.jpg", logoDataUri) else rawHtml
        }.getOrElse {
            "<!DOCTYPE html><html lang='it'><body style='font-family:sans-serif;padding:24px'><h2>PACOO</h2><p>Impossibile caricare index.html.</p></body></html>"
        }
    }

    BackHandler(enabled = true) {
        val wv = webViewRef
        if (wv == null) {
            (context as? Activity)?.finish()
        } else {
            wv.evaluateJavascript("window.pacooHandleBack ? window.pacooHandleBack() : false") { result ->
                if (result != "true") {
                    (context as? Activity)?.finish()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopLiveLocationUpdates?.invoke()
            stopLiveLocationUpdates = null
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            webViewRef?.apply {
                stopLoading()
                removeJavascriptInterface("PacooAndroid")
                destroy()
            }
            webViewRef = null
            printWebViewRef?.apply {
                stopLoading()
                destroy()
            }
            printWebViewRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4FAFF))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("pacoo_pwa_webview"),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(AndroidColor.parseColor("#F4FAFF"))
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.setGeolocationEnabled(true)
                    settings.allowFileAccess = true
                    settings.allowContentAccess = true
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE

                    addJavascriptInterface(
                        PacooAndroidBridge(
                            onRequestLocation = { withFeedback ->
                                post {
                                    if (DeviceLocationHelper.hasLocationPermission(ctx)) {
                                        deliverNativeLocation(withFeedback)
                                    } else {
                                        pendingNativeLocFeedback = withFeedback
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                }
                            },
                            onAskStefano = { requestId, message, historyJson ->
                                scope.launch {
                                    val safeId = JSONObject.quote(requestId)
                                    val turns = parseHistoryTurns(historyJson)
                                    try {
                                        val finalReply = stefanoRepository.streamReply(
                                            userMessage = message,
                                            history = turns,
                                            onPartialText = { partial ->
                                                val safePartial = JSONObject.quote(partial)
                                                post {
                                                    evaluateJavascript(
                                                        "window.pacooStefanoStreamDelta && window.pacooStefanoStreamDelta($safeId, $safePartial)",
                                                        null
                                                    )
                                                }
                                            }
                                        )
                                        if (finalReply.isNotBlank()) {
                                            val safeFinal = JSONObject.quote(finalReply)
                                            post {
                                                evaluateJavascript(
                                                    "window.pacooStefanoReply && window.pacooStefanoReply($safeId, $safeFinal)",
                                                    null
                                                )
                                            }
                                        } else {
                                            val err = JSONObject.quote("Stefano ha restituito una risposta vuota. Riprova tra poco.")
                                            post {
                                                evaluateJavascript(
                                                    "window.pacooStefanoError && window.pacooStefanoError($safeId, $err)",
                                                    null
                                                )
                                            }
                                        }
                                    } catch (e: TimeoutCancellationException) {
                                        Log.e(TAG, "Stefano Gemini streaming timed out", e)
                                        val err = JSONObject.quote("Tempo scaduto nella risposta AI. Riprova tra qualche istante.")
                                        post {
                                            evaluateJavascript(
                                                "window.pacooStefanoError && window.pacooStefanoError($safeId, $err)",
                                                null
                                            )
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Stefano Firebase AI Logic failed", e)
                                        val err = JSONObject.quote(
                                            e.localizedMessage ?: "Errore nella risposta AI di Stefano."
                                        )
                                        post {
                                            evaluateJavascript(
                                                "window.pacooStefanoError && window.pacooStefanoError($safeId, $err)",
                                                null
                                            )
                                        }
                                    }
                                }
                            },
                            onOpenExternalUrl = { rawUrl ->
                                post {
                                    runCatching {
                                        val uri = Uri.parse(rawUrl)
                                        val scheme = uri.scheme?.lowercase()
                                        if (scheme == "https" || scheme == "http" || scheme == "geo" || scheme == "mailto" || scheme == "tel") {
                                            ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                        }
                                    }.onFailure { err ->
                                        Log.e(TAG, "Failed to open external URL: $rawUrl", err)
                                    }
                                }
                            },
                            onStartVisualSearch = { source, languageCode ->
                                post {
                                    pendingCapturePurpose = "lens"
                                    pendingLensLanguage = languageCode.ifBlank { "it" }
                                    if (source.equals("gallery", ignoreCase = true)) {
                                        lensGalleryLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } else {
                                        val hasCameraPerm = ContextCompat.checkSelfPermission(
                                            ctx,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasCameraPerm) {
                                            launchLensCameraCapture()
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    }
                                }
                            },
                            onPrintHtmlDocument = { jobName, htmlDocument ->
                                post {
                                    runCatching {
                                        val printManager = ctx.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                                            ?: return@runCatching
                                        val safeJobName = jobName
                                            .replace(Regex("[^A-Za-z0-9_\\- ]"), "")
                                            .trim()
                                            .ifBlank { "PACOO_Merch_A4" }
                                            .take(64)
                                        printWebViewRef?.destroy()
                                        val pWebView = WebView(ctx).apply {
                                            settings.javaScriptEnabled = false
                                            settings.allowFileAccess = false
                                            settings.allowContentAccess = false
                                            webViewClient = object : WebViewClient() {
                                                override fun onPageFinished(view: WebView?, url: String?) {
                                                    val adapter = view?.createPrintDocumentAdapter(safeJobName) ?: return
                                                    val attrs = PrintAttributes.Builder()
                                                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                                                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                                                        .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                                                        .build()
                                                    printManager.print(safeJobName, adapter, attrs)
                                                }
                                            }
                                        }
                                        printWebViewRef = pWebView
                                        pWebView.loadDataWithBaseURL(
                                            "https://pacoo.local/",
                                            htmlDocument,
                                            "text/html",
                                            "UTF-8",
                                            null
                                        )
                                    }.onFailure { err ->
                                        Log.e(TAG, "Failed to start A4 print job", err)
                                    }
                                }
                            },
                            onAutoFillProductFromPhoto = { imageDataUrl, languageCode ->
                                scope.launch {
                                    val bitmap = withContext(Dispatchers.IO) {
                                        decodeBitmapFromDataUrl(imageDataUrl, 800)
                                    }
                                    if (bitmap == null) {
                                        val err = JSONObject.quote("Impossibile decodificare l'immagine per l'analisi AI. Riprova con un'altra foto.")
                                        post {
                                            evaluateJavascript("window.pacooMerchantAiFillError && window.pacooMerchantAiFillError($err)", null)
                                        }
                                        return@launch
                                    }
                                    analyzeMerchantAutoFillBitmap(bitmap, languageCode.ifBlank { "it" }, null, 0, 0)
                                }
                            },
                            onStartMerchantAiCapture = { source, languageCode ->
                                post {
                                    pendingCapturePurpose = "merchant_autofill"
                                    pendingLensLanguage = languageCode.ifBlank { "it" }
                                    if (source.equals("gallery", ignoreCase = true)) {
                                        lensGalleryLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } else {
                                        val hasCameraPerm = ContextCompat.checkSelfPermission(
                                            ctx,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasCameraPerm) {
                                            launchLensCameraCapture()
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    }
                                }
                            },
                            onGetLiveCodeStatsJson = {
                                runCatching {
                                    val rawBytes = ctx.assets.open("index.html").use { it.readBytes() }
                                    val lineCount = rawBytes.count { it == '\n'.code.toByte() } + 1
                                    val hasLogo = runCatching {
                                        ctx.assets.open("pacoo_logo.jpg").use { true }
                                    }.getOrDefault(false)
                                    JSONObject().apply {
                                        put("bytes", rawBytes.size)
                                        put("lines", lineCount)
                                        put("hasLogo", hasLogo)
                                        put("platform", "android")
                                    }.toString()
                                }.getOrDefault("{}")
                            },
                            onExportBackupZip = { fileName, masterPromptText, promptLogText, stateJson, readmeText ->
                                scope.launch {
                                    val safeFileName = fileName
                                        .replace(Regex("[^A-Za-z0-9._-]"), "_")
                                        .ifBlank { "pacoo-backup.zip" }
                                        .let { if (it.endsWith(".zip", ignoreCase = true)) it else "$it.zip" }
                                    val zipBytes = withContext(Dispatchers.IO) {
                                        runCatching {
                                            val baos = ByteArrayOutputStream()
                                            ZipOutputStream(baos).use { zos ->
                                                val indexBytes = ctx.assets.open("index.html").use { it.readBytes() }
                                                zos.putNextEntry(ZipEntry("index.html"))
                                                zos.write(indexBytes)
                                                zos.closeEntry()

                                                runCatching {
                                                    val logoBytes = ctx.assets.open("pacoo_logo.jpg").use { it.readBytes() }
                                                    zos.putNextEntry(ZipEntry("pacoo_logo.jpg"))
                                                    zos.write(logoBytes)
                                                    zos.closeEntry()
                                                }

                                                zos.putNextEntry(ZipEntry("PROMPT_COMPLETO_GEMINI_AI_STUDIO.txt"))
                                                zos.write(masterPromptText.toByteArray(Charsets.UTF_8))
                                                zos.closeEntry()

                                                zos.putNextEntry(ZipEntry("PROMPT_CHANGELOG.log"))
                                                zos.write(promptLogText.toByteArray(Charsets.UTF_8))
                                                zos.closeEntry()

                                                zos.putNextEntry(ZipEntry("pacoo_live_state_backup.json"))
                                                zos.write(stateJson.toByteArray(Charsets.UTF_8))
                                                zos.closeEntry()

                                                zos.putNextEntry(ZipEntry("README_RIPRISTINO.txt"))
                                                zos.write(readmeText.toByteArray(Charsets.UTF_8))
                                                zos.closeEntry()
                                            }
                                            baos.toByteArray()
                                        }.getOrElse { err ->
                                            Log.e(TAG, "Failed generating backup ZIP", err)
                                            null
                                        }
                                    }
                                    if (zipBytes == null) {
                                        val err = JSONObject.quote("Errore durante la creazione dell'archivio ZIP.")
                                        post {
                                            evaluateJavascript("window.pacooBackupZipResult && window.pacooBackupZipResult(false, $err)", null)
                                        }
                                        return@launch
                                    }
                                    pendingBackupBytes = zipBytes
                                    pendingBackupFileName = safeFileName
                                    runCatching {
                                        saveBackupZipLauncher.launch(safeFileName)
                                    }.onFailure { err ->
                                        Log.w(TAG, "CreateDocument unavailable, falling back to share sheet", err)
                                        pendingBackupBytes = null
                                        runCatching {
                                            val dir = File(ctx.cacheDir, "backups").apply { mkdirs() }
                                            val outFile = File(dir, safeFileName).apply { writeBytes(zipBytes) }
                                            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", outFile)
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/zip"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_SUBJECT, safeFileName)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            ctx.startActivity(Intent.createChooser(shareIntent, "Salva o condividi Backup ZIP PACOO"))
                                            val okMsg = JSONObject.quote("📦 Backup ZIP \"$safeFileName\" pronto per il salvataggio o la condivisione!")
                                            post {
                                                evaluateJavascript("window.pacooBackupZipResult && window.pacooBackupZipResult(true, $okMsg)", null)
                                            }
                                        }.onFailure { shareErr ->
                                            Log.e(TAG, "Share fallback failed", shareErr)
                                            val errMsg = JSONObject.quote("Impossibile salvare il file ZIP su questo dispositivo.")
                                            post {
                                                evaluateJavascript("window.pacooBackupZipResult && window.pacooBackupZipResult(false, $errMsg)", null)
                                            }
                                        }
                                    }
                                }
                            },
                            onExportSiteHtmlBackup = { fileName ->
                                scope.launch {
                                    val safeFileName = fileName
                                        .replace(Regex("[^A-Za-z0-9._-]"), "_")
                                        .ifBlank { "index.html" }
                                        .let { if (it.endsWith(".html", ignoreCase = true)) it else "$it.html" }
                                    val htmlBytes = withContext(Dispatchers.IO) {
                                        runCatching {
                                            ctx.assets.open("index.html").use { it.readBytes() }
                                        }.getOrNull()
                                    }
                                    if (htmlBytes == null) {
                                        val err = JSONObject.quote("Impossibile leggere index.html.")
                                        post {
                                            evaluateJavascript("window.pacooBackupZipResult && window.pacooBackupZipResult(false, $err)", null)
                                        }
                                        return@launch
                                    }
                                    pendingBackupBytes = htmlBytes
                                    pendingBackupFileName = safeFileName
                                    runCatching {
                                        saveBackupHtmlLauncher.launch(safeFileName)
                                    }.onFailure {
                                        pendingBackupBytes = null
                                        val err = JSONObject.quote("Selettore file non disponibile su questo dispositivo.")
                                        post {
                                            evaluateJavascript("window.pacooBackupZipResult && window.pacooBackupZipResult(false, $err)", null)
                                        }
                                    }
                                }
                            }
                        ),
                        "PacooAndroid"
                    )

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val uri = request?.url ?: return false
                            val scheme = uri.scheme?.lowercase().orEmpty()
                            val host = uri.host.orEmpty()
                            if (scheme == "mailto" || scheme == "tel" || ((scheme == "http" || scheme == "https") && host != "pacoo.local")) {
                                runCatching {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                }
                                return true
                            }
                            return false
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) {
                                Log.w(TAG, "WebView main-frame error: ${error?.description}")
                            }
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?
                        ): Boolean {
                            Log.w(TAG, "WebView render process gone (didCrash=${detail?.didCrash()}), reloading content")
                            view?.loadDataWithBaseURL(
                                "https://pacoo.local/",
                                htmlContent,
                                "text/html",
                                "UTF-8",
                                null
                            )
                            return true
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onGeolocationPermissionsShowPrompt(
                            origin: String?,
                            callback: GeolocationPermissions.Callback?
                        ) {
                            if (origin == null || callback == null) return
                            if (DeviceLocationHelper.hasLocationPermission(ctx)) {
                                callback.invoke(origin, true, false)
                            } else {
                                pendingGeoPrompt = origin to callback
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }

                        override fun onShowFileChooser(
                            webView: WebView?,
                            filePathCallback: ValueCallback<Array<Uri>>?,
                            fileChooserParams: FileChooserParams?
                        ): Boolean {
                            pendingFileCallback?.onReceiveValue(null)
                            pendingFileCallback = filePathCallback
                            return runCatching {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                                true
                            }.getOrElse { err ->
                                Log.e(TAG, "Failed to launch photo picker", err)
                                pendingFileCallback?.onReceiveValue(null)
                                pendingFileCallback = null
                                false
                            }
                        }
                    }

                    loadDataWithBaseURL(
                        "https://pacoo.local/",
                        htmlContent,
                        "text/html",
                        "UTF-8",
                        null
                    )
                    webViewRef = this
                }
            }
        )
    }
}

private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return@runCatching ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val origW = info.size.width
                val origH = info.size.height
                val maxSide = maxOf(origW, origH)
                if (maxSide > maxDim && maxSide > 0) {
                    val scale = maxDim.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (origW * scale).toInt().coerceAtLeast(1),
                        (origH * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        }
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (origW / (sampleSize * 2) >= maxDim && origH / (sampleSize * 2) >= maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val maxSide = maxOf(decoded.width, decoded.height)
        if (maxSide <= maxDim) {
            decoded
        } else {
            val scale = maxDim.toFloat() / maxSide.toFloat()
            val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
            val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        }
    }.getOrNull()
}

private fun encodePreviewDataUrl(bitmap: Bitmap, maxDim: Int): String {
    val maxSide = maxOf(bitmap.width, bitmap.height)
    val preview = if (maxSide <= maxDim) {
        bitmap
    } else {
        val scale = maxDim.toFloat() / maxSide.toFloat()
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }
    val out = ByteArrayOutputStream()
    preview.compress(Bitmap.CompressFormat.JPEG, 80, out)
    if (preview !== bitmap) preview.recycle()
    val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    return "data:image/jpeg;base64,$b64"
}

private fun decodeBitmapFromDataUrl(dataUrl: String, maxDim: Int): Bitmap? {
    return runCatching {
        val commaIdx = dataUrl.indexOf(',')
        val b64 = if (commaIdx >= 0) dataUrl.substring(commaIdx + 1) else dataUrl
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val maxSide = maxOf(decoded.width, decoded.height)
        if (maxSide <= maxDim) {
            decoded
        } else {
            val scale = maxDim.toFloat() / maxSide.toFloat()
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            ).also {
                if (it !== decoded) decoded.recycle()
            }
        }
    }.getOrNull()
}

@Suppress("DEPRECATION")
private fun encodeCompressedProductDataUrl(bitmap: Bitmap, maxBytes: Int): Pair<String, Int> {
    val out = ByteArrayOutputStream()
    val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Bitmap.CompressFormat.WEBP_LOSSY
    } else {
        Bitmap.CompressFormat.WEBP
    }
    var working = bitmap
    var quality = 75
    var bytes: ByteArray
    var pass = 0
    while (true) {
        out.reset()
        working.compress(format, quality, out)
        bytes = out.toByteArray()
        if (bytes.size <= maxBytes || pass >= 8) break
        pass++
        if (quality > 45) {
            quality -= 10
        } else {
            val nextW = (working.width * 0.82f).toInt().coerceAtLeast(240)
            val nextH = (working.height * 0.82f).toInt().coerceAtLeast(240)
            val scaled = Bitmap.createScaledBitmap(working, nextW, nextH, true)
            if (working !== bitmap) working.recycle()
            working = scaled
        }
    }
    if (working !== bitmap) working.recycle()
    val dataUrl = "data:image/webp;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    return dataUrl to bytes.size
}

private fun parseHistoryTurns(historyJson: String): List<StefanoChatTurn> {
    return runCatching {
        val arr = JSONArray(historyJson)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val role = obj.optString("role")
                val text = obj.optString("text")
                if (role.isNotBlank() && text.isNotBlank()) {
                    add(StefanoChatTurn(role = role, text = text))
                }
            }
        }
    }.getOrDefault(emptyList())
}
