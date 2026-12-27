package com.example.core

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed interface NavigationIntent {
  data object Empty : NavigationIntent
  data class LoadUrl(val url: String) : NavigationIntent
  data class BlockedScheme(val scheme: String) : NavigationIntent
}

/**
 * Contract for PandaFox Alpha's core navigation logic.
 * Kept strictly separate from GeckoView and Android UI layers.
 */
interface BrowserCore {
  val runtimeName: String
  val isNativeRustActive: Boolean

  fun resolveOmniboxInput(rawInput: String): NavigationIntent
  fun isAllowedNavigationScheme(url: String): Boolean
  fun formatDisplayHost(url: String): String
}

/**
 * JNI bridge targeting `libpandafox_core.so` built from `/rust/pandafox_core`.
 * Falls back cleanly if the native shared object is not packaged in the current build.
 */
object NativeRustBridge {
  private val loaded: Boolean = try {
    System.loadLibrary("pandafox_core")
    true
  } catch (_: UnsatisfiedLinkError) {
    false
  } catch (_: SecurityException) {
    false
  }

  fun isLoaded(): Boolean = loaded

  external fun nativeResolveOmniboxInput(input: String): String
  external fun nativeIsAllowedScheme(url: String): Boolean
  external fun nativeFormatDisplayHost(url: String): String
}

private const val BLOCKED_PREFIX = "BLOCKED:"
private const val GOOGLE_SEARCH_PREFIX = "https://www.google.com/search?q="
private val BLOCKED_SCHEMES = listOf("javascript:", "file:", "content:", "data:", "intent:", "vbscript:")

private class RustBackedBrowserCore : BrowserCore {
  override val runtimeName: String = "Rust JNI"
  override val isNativeRustActive: Boolean = true

  override fun resolveOmniboxInput(rawInput: String): NavigationIntent {
    val result = NativeRustBridge.nativeResolveOmniboxInput(rawInput)
    return when {
      result.isEmpty() -> NavigationIntent.Empty
      result.startsWith(BLOCKED_PREFIX) ->
        NavigationIntent.BlockedScheme(result.removePrefix(BLOCKED_PREFIX))
      else -> NavigationIntent.LoadUrl(result)
    }
  }

  override fun isAllowedNavigationScheme(url: String): Boolean =
    NativeRustBridge.nativeIsAllowedScheme(url)

  override fun formatDisplayHost(url: String): String =
    NativeRustBridge.nativeFormatDisplayHost(url)
}

/**
 * Exact deterministic Kotlin mirror of `/rust/pandafox_core/src/lib.rs`.
 * Used automatically when NDK/Rust toolchain is not available to compile `.so` binaries.
 */
private class KotlinFallbackBrowserCore : BrowserCore {
  override val runtimeName: String = "Kotlin bridge"
  override val isNativeRustActive: Boolean = false

  override fun resolveOmniboxInput(rawInput: String): NavigationIntent {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return NavigationIntent.Empty

    val lower = trimmed.lowercase()
    val blocked = BLOCKED_SCHEMES.firstOrNull { lower.startsWith(it) }
    if (blocked != null) {
      return NavigationIntent.BlockedScheme(blocked.removeSuffix(":"))
    }

    if (lower.startsWith("https://") || lower.startsWith("http://")) {
      val rest = if (lower.startsWith("https://")) trimmed.substring(8) else trimmed.substring(7)
      val authority = rest.substringBefore('/').substringBefore('?').substringBefore('#')
      if (authority.isEmpty()) return NavigationIntent.Empty
      return NavigationIntent.LoadUrl(trimmed)
    }

    if (lower == "about:blank") {
      return NavigationIntent.LoadUrl("about:blank")
    }

    if (looksLikeHost(trimmed)) {
      val scheme = if (isLocalAddress(trimmed)) "http://" else "https://"
      return NavigationIntent.LoadUrl("$scheme$trimmed")
    }

    val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.toString())
    return NavigationIntent.LoadUrl("$GOOGLE_SEARCH_PREFIX$encoded")
  }

  override fun isAllowedNavigationScheme(url: String): Boolean {
    val lower = url.trim().lowercase()
    return lower.startsWith("https://") || lower.startsWith("http://") || lower == "about:blank"
  }

  override fun formatDisplayHost(url: String): String {
    val trimmed = url.trim()
    if (trimmed.isEmpty() || trimmed.equals("about:blank", ignoreCase = true)) {
      return ""
    }
    val lower = trimmed.lowercase()
    val withoutScheme = when {
      lower.startsWith("https://") -> trimmed.substring(8)
      lower.startsWith("http://") -> trimmed.substring(7)
      else -> trimmed
    }
    val authority = withoutScheme
      .substringBefore('/')
      .substringBefore('?')
      .substringBefore('#')
    return if (authority.startsWith("www.", ignoreCase = true)) {
      authority.substring(4)
    } else {
      authority
    }
  }

  private fun looksLikeHost(input: String): Boolean {
    if (input.isEmpty() || input.any { it.isWhitespace() }) return false
    val authority = input
      .substringBefore('/')
      .substringBefore('?')
      .substringBefore('#')
    val host = authority.substringBefore(':').lowercase()
    if (host == "localhost") return true

    val octets = host.split('.')
    if (octets.size == 4 && octets.all { it.toIntOrNull() in 0..255 }) {
      return true
    }

    val dotIndex = host.lastIndexOf('.')
    if (dotIndex > 0 && dotIndex + 2 < host.length) {
      val tld = host.substring(dotIndex + 1)
      val labelsValid = host.split('.').all { label ->
        label.isNotEmpty() &&
          !label.startsWith('-') &&
          !label.endsWith('-') &&
          label.all { it in 'a'..'z' || it in '0'..'9' || it == '-' }
      }
      if (labelsValid && tld.all { it in 'a'..'z' }) {
        return true
      }
    }
    return false
  }

  private fun isLocalAddress(input: String): Boolean {
    val authority = input.substringBefore('/')
    val host = authority.substringBefore(':').lowercase()
    return host == "localhost" || host == "127.0.0.1"
  }
}

object BrowserCoreProvider {
  val instance: BrowserCore by lazy {
    if (NativeRustBridge.isLoaded()) {
      RustBackedBrowserCore()
    } else {
      KotlinFallbackBrowserCore()
    }
  }
}
