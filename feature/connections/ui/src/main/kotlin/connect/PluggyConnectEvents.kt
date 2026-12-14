package com.usesecuro.feature.connections.ui.connect

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Pluggy Connect's page, loaded the way its React Native SDK loads it (`react-native-pluggy-connect`),
 * talks to the app through `window.ReactNativeWebView.postMessage`: a JSON `{type, message}` where a
 * `LOCATION` message is a query string with the events so far, and `OAUTH_OPEN` / `LINK_OPEN` carry
 * an address to open outside.
 */
internal sealed interface PluggyEvent {
    /** The bank is connected: [itemId] is Pluggy's item, which Securo stores. */
    data class Success(val itemId: String) : PluggyEvent

    /** The user closed the window (or sent it to the background). */
    data object Close : PluggyEvent

    /** Connect couldn't start ([code] is its `CONNECT_…` code), or failed with the item. */
    data class Error(val code: String?) : PluggyEvent

    /** A bank's own sign-in page, or a link: opened in the browser or the bank's app. */
    data class OpenOutside(val url: String) : PluggyEvent

    /** Anything else (Connect opened, a step done, an event already seen). */
    data object Other : PluggyEvent
}

/** Reads Connect's messages, skipping a `LOCATION` it sends again with the same timestamp. */
internal class PluggyEventReader {
    private var lastTimestamp: String? = null

    fun read(message: String): PluggyEvent {
        if (message.length > MAX_MESSAGE_CHARS) return PluggyEvent.Other
        val type = jsonString(message, "type") ?: return PluggyEvent.Other
        val body = jsonString(message, "message") ?: return PluggyEvent.Other
        return when (type) {
            "OAUTH_OPEN", "LINK_OPEN" -> body.takeIf(::isHttps)?.let(PluggyEvent::OpenOutside) ?: PluggyEvent.Other
            "LOCATION" -> location(body)
            else -> PluggyEvent.Other
        }
    }

    private fun location(url: String): PluggyEvent {
        val params = queryParams(url)
        val last = params["events"]?.split(',')?.lastOrNull()?.takeIf(String::isNotBlank) ?: return PluggyEvent.Other
        val timestamp = params["timestamp"]
        if (lastTimestamp != null && lastTimestamp == timestamp) return PluggyEvent.Other
        lastTimestamp = timestamp
        return when (last) {
            "SUCCESS" -> params["item_id"]?.takeIf(String::isNotBlank)?.let(PluggyEvent::Success) ?: PluggyEvent.Error(null)
            "CLOSE", "IN_BACKGROUND" -> PluggyEvent.Close
            "ERROR" -> PluggyEvent.Error(ERROR_CODE.find(params["error"].orEmpty())?.groupValues?.get(1))
            else -> PluggyEvent.Other
        }
    }

    private companion object {
        /** Codes Connect puts first in an error it couldn't start with: `CONNECT_EMBED_ORIGIN_NOT_ALLOWED: …`. */
        val ERROR_CODE = Regex("^(CONNECT_[A-Z0-9_]+):")
    }
}

/** Pluggy Connect's page, as the React Native SDK opens it. */
internal fun pluggyConnectUrl(token: String, updateItemId: String?, language: String, dark: Boolean, withSandbox: Boolean): String {
    val params = buildList {
        add("connect_token" to token)
        updateItemId?.let { add("update_item" to it) }
        if (withSandbox) add("with_sandbox" to "true")
        add("lang" to pluggyLanguage(language))
        add("theme" to if (dark) "dark" else "light")
    }
    return PLUGGY_CONNECT_URL + "/?" + params.joinToString("&") { (key, value) -> key + "=" + URLEncoder.encode(value, UTF_8) }
}

/** Connect speaks Portuguese, Spanish and English. */
internal fun pluggyLanguage(language: String): String = when (language) {
    "pt", "es" -> language
    else -> "en"
}

/** Where Connect runs; the only origin the app takes messages from. */
internal const val PLUGGY_CONNECT_URL = "https://connect.pluggy.ai"

/** Pluggy's own pages the window may move to; anything else opens outside the app. */
internal fun isPluggyPage(url: String): Boolean {
    val host = runCatching { URI(url) }.getOrNull()?.takeIf { it.scheme == "https" }?.host ?: return false
    return host != PLUGGY_ACCOUNT_HOST && (host == PLUGGY_HOST || host.endsWith(".$PLUGGY_HOST"))
}

private const val PLUGGY_HOST = "pluggy.ai"

/** Pluggy's user portal: its links open in the browser, as in the SDK. */
private const val PLUGGY_ACCOUNT_HOST = "meu.pluggy.ai"

private fun isHttps(url: String): Boolean = runCatching { URI(url) }.getOrNull()?.scheme == "https"

/** The query of [url] (or [url] itself when it is only a query), decoded. */
private fun queryParams(url: String): Map<String, String> {
    val query = url.substringAfter('?', url).substringBefore('#')
    return query.split('&').mapNotNull { pair ->
        val key = pair.substringBefore('=')
        if (key.isEmpty()) return@mapNotNull null
        decode(key) to decode(pair.substringAfter('=', ""))
    }.toMap()
}

private fun decode(text: String): String = runCatching { URLDecoder.decode(text, UTF_8) }.getOrDefault(text)

/** The charset by name: `URLEncoder` and `URLDecoder` take a `Charset` only from API 33. */
private const val UTF_8 = "UTF-8"

/** Connect's messages are a few hundred characters; anything far larger isn't one of them. */
private const val MAX_MESSAGE_CHARS = 16_384

/** A top-level string field of a small JSON object; `null` when it isn't one. */
// off-main: a message capped at MAX_MESSAGE_CHARS parses in microseconds, and reading it on the
// WebView's own thread keeps Connect's events in order.
private fun jsonString(json: String, field: String): String? = runCatching {
    ((Json.parseToJsonElement(json) as? JsonObject)?.get(field) as? JsonPrimitive)?.takeIf { it.isString }?.content
}.getOrNull()
