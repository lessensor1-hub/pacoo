package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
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
import com.example.data.DeviceLocationHelper
import com.example.ui.theme.PacooTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PacooTheme {
                PacooStandalonePwaHost()
            }
        }
    }
}

private class PacooAndroidBridge(
    private val onRequestLocation: (Boolean) -> Unit
) {
    @JavascriptInterface
    fun requestLocation(withFeedback: Boolean) {
        onRequestLocation(withFeedback)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PacooStandalonePwaHost() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var pendingGeoPrompt by remember { mutableStateOf<Pair<String, GeolocationPermissions.Callback>?>(null) }
    var pendingNativeLocFeedback by remember { mutableStateOf<Boolean?>(null) }

    val deliverNativeLocation: (Boolean) -> Unit = { withFeedback ->
        scope.launch {
            val point = DeviceLocationHelper.fetchCurrentLocation(context)
            val wv = webViewRef ?: return@launch
            if (point != null) {
                wv.evaluateJavascript(
                    "window.pacooSetDeviceLocation && window.pacooSetDeviceLocation(${point.lat}, ${point.lng}, ${point.accuracyMeters}, $withFeedback)",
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

    val htmlContent = remember(context) {
        runCatching {
            context.assets.open("index.html").bufferedReader(Charsets.UTF_8).use { it.readText() }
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
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            webViewRef?.apply {
                stopLoading()
                removeJavascriptInterface("PacooAndroid")
                destroy()
            }
            webViewRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("pacoo_pwa_webview"),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(AndroidColor.parseColor("#F8FAFC"))
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.setGeolocationEnabled(true)
                    settings.allowFileAccess = true
                    settings.allowContentAccess = true
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE

                    addJavascriptInterface(
                        PacooAndroidBridge { withFeedback ->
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
                        "PacooAndroid"
                    )

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val uri = request?.url ?: return false
                            val host = uri.host.orEmpty()
                            if ((uri.scheme == "http" || uri.scheme == "https") && host != "pacoo.local") {
                                runCatching {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                }
                                return true
                            }
                            return false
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
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                            return true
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
