package com.usesecuro.feature.connections.ui.connect

import android.annotation.SuppressLint
import android.content.pm.ApplicationInfo
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.usesecuro.feature.connections.repositoryapi.WidgetSession

/**
 * Pluggy Connect inside the app, as Pluggy's React Native SDK runs it: the bank's sign-in happens
 * on Pluggy's own page, and the app only hears what Connect posts (from its origin alone). A bank
 * that signs in on its own page or app opens outside, and sends the user back to the app.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun PluggyConnectWindow(
    session: WidgetSession,
    onEvent: (PluggyEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val language = LocalLocale.current.platformLocale.language
    val background = MaterialTheme.colorScheme.surface
    val dark = background.luminance() < DARK_LUMINANCE
    val withSandbox = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    val url = remember(session, language, dark, withSandbox) {
        pluggyConnectUrl(session.token, session.updateItemId, language, dark, withSandbox)
    }
    val currentOnEvent by rememberUpdatedState(onEvent)
    val holder = remember { WebViewHolder() }
    // Back moves back inside Connect first; at its first screen it closes the window.
    BackHandler {
        val webView = holder.webView
        if (webView?.canGoBack() == true) webView.goBack() else currentOnEvent(PluggyEvent.Close)
    }
    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            WebView(viewContext).apply {
                // AndroidView hands its view wrap_content, and a WebView told to wrap its content
                // lays the page out on a zero-high viewport: Connect sizes itself with
                // `height: 100%`, so it drew nothing but its close button.
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundColor(background.toArgb())
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    javaScriptCanOpenWindowsAutomatically = false
                    setSupportMultipleWindows(false)
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    setGeolocationEnabled(false)
                }
                webViewClient = PluggyWebViewClient { currentOnEvent(it) }
                if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                    val reader = PluggyEventReader()
                    WebViewCompat.addWebMessageListener(this, SDK_BRIDGE, setOf(PLUGGY_CONNECT_URL)) { _, message, _, isMainFrame, _ ->
                        if (isMainFrame) message.data?.let { currentOnEvent(reader.read(it)) }
                    }
                    loadUrl(url)
                } else {
                    // Without its messages the app couldn't tell when the bank is connected.
                    currentOnEvent(PluggyEvent.Error(UNSUPPORTED_WEBVIEW))
                }
                holder.webView = this
            }
        },
        onRelease = { webView ->
            holder.webView = null
            webView.stopLoading()
            webView.destroy()
        },
    )
}

/** Keeps Connect on Pluggy's pages; anything else opens outside the app. */
private class PluggyWebViewClient(private val onEvent: (PluggyEvent) -> Unit) : WebViewClient() {
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        if (!request.isForMainFrame) return false
        val target = request.url.toString()
        if (isPluggyPage(target)) return false
        if (request.url.scheme == HTTPS) onEvent(PluggyEvent.OpenOutside(target))
        return true
    }

    /** A crashed page ends the window instead of the app. */
    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        onEvent(PluggyEvent.Error(RENDERER_GONE))
        return true
    }
}

private class WebViewHolder {
    var webView: WebView? = null
}

/** The object Connect posts to when the React Native SDK hosts it. */
private const val SDK_BRIDGE = "ReactNativeWebView"
private const val HTTPS = "https"
private const val UNSUPPORTED_WEBVIEW = "CONNECT_WEBVIEW_UNSUPPORTED"
private const val RENDERER_GONE = "CONNECT_RENDERER_GONE"

/** Below it, the app's surface is dark and Connect opens in its dark theme. */
private const val DARK_LUMINANCE = 0.5f
