package com.example.engine

import android.content.Context
import android.util.Log
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSession.ContentDelegate
import org.mozilla.geckoview.GeckoSession.NavigationDelegate
import org.mozilla.geckoview.GeckoSession.PermissionDelegate
import org.mozilla.geckoview.GeckoSession.ProgressDelegate
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.WebResponse

/**
 * Isolated owner for Mozilla GeckoView's process-wide [GeckoRuntime] and session helpers.
 *
 * Scoping the runtime to `applicationContext` prevents Activity leaks and avoids spawning
 * duplicate Gecko runtimes across configuration changes.
 */
object GeckoViewManager {
  private const val TAG = "PandaFoxGecko"

  @Volatile
  private var runtime: GeckoRuntime? = null

  fun getOrCreateRuntime(context: Context, javaScriptEnabled: Boolean = true): GeckoRuntime {
    val existing = runtime
    if (existing != null) return existing

    return synchronized(this) {
      runtime ?: run {
        val appContext = context.applicationContext
        val settings = GeckoRuntimeSettings.Builder()
          .javaScriptEnabled(javaScriptEnabled)
          .aboutConfigEnabled(false)
          .consoleOutput(false)
          .build()
        val created = try {
          GeckoRuntime.create(appContext, settings)
        } catch (e: IllegalStateException) {
          Log.w(TAG, "GeckoRuntime already existed, reusing default instance", e)
          GeckoRuntime.getDefault(appContext)
        }
        runtime = created
        created
      }
    }
  }

  fun setJavaScriptEnabled(enabled: Boolean) {
    runtime?.settings?.javaScriptEnabled = enabled
  }

  fun createSession(
    context: Context,
    javaScriptEnabled: Boolean,
    isSchemeAllowed: (String) -> Boolean,
    callbacks: SessionCallbacks,
  ): GeckoSession {
    val sessionSettings = GeckoSessionSettings.Builder()
      .usePrivateMode(false)
      .build()

    val session = GeckoSession(sessionSettings)

    session.navigationDelegate = object : NavigationDelegate {
      override fun onLocationChange(
        session: GeckoSession,
        url: String?,
        perms: MutableList<PermissionDelegate.ContentPermission>,
        hasUserGesture: Boolean,
      ) {
        callbacks.onLocationChange(url.orEmpty())
      }

      override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
        callbacks.onCanGoBack(canGoBack)
      }

      override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
        callbacks.onCanGoForward(canGoForward)
      }

      override fun onLoadRequest(
        session: GeckoSession,
        request: NavigationDelegate.LoadRequest,
      ): GeckoResult<AllowOrDeny> {
        val allowed = isSchemeAllowed(request.uri)
        if (!allowed) {
          callbacks.onBlockedScheme(request.uri)
          return GeckoResult.deny()
        }
        return GeckoResult.allow()
      }

      override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession>? {
        if (isSchemeAllowed(uri)) {
          callbacks.onNewTabRequested(uri)
        } else {
          callbacks.onBlockedScheme(uri)
        }
        return null
      }

      override fun onLoadError(
        session: GeckoSession,
        uri: String?,
        error: WebRequestError,
      ): GeckoResult<String>? {
        callbacks.onLoadError(uri.orEmpty(), error.code)
        return null
      }
    }

    session.progressDelegate = object : ProgressDelegate {
      override fun onPageStart(session: GeckoSession, url: String) {
        callbacks.onPageStart(url)
      }

      override fun onPageStop(session: GeckoSession, success: Boolean) {
        callbacks.onPageStop(success)
      }

      override fun onProgressChange(session: GeckoSession, progress: Int) {
        callbacks.onProgressChange(progress)
      }

      override fun onSecurityChange(
        session: GeckoSession,
        securityInfo: ProgressDelegate.SecurityInformation,
      ) {
        callbacks.onSecurityChange(securityInfo.isSecure)
      }
    }

    session.contentDelegate = object : ContentDelegate {
      override fun onTitleChange(session: GeckoSession, title: String?) {
        callbacks.onTitleChange(title.orEmpty())
      }

      override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
        val uri = response.uri
        if (!isSchemeAllowed(uri)) {
          callbacks.onBlockedScheme(uri)
          return
        }
        val contentType = response.headers["Content-Type"] ?: response.headers["content-type"]
        val contentLength = (response.headers["Content-Length"] ?: response.headers["content-length"])
          ?.toLongOrNull() ?: -1L
        callbacks.onDownloadRequested(uri, contentType, contentLength)
      }

      override fun onCrash(session: GeckoSession) {
        Log.e(TAG, "GeckoSession content process crashed")
        callbacks.onContentProcessTerminated(crashed = true)
      }

      override fun onKill(session: GeckoSession) {
        Log.w(TAG, "GeckoSession content process killed by OS")
        callbacks.onContentProcessTerminated(crashed = false)
      }
    }

    session.open(getOrCreateRuntime(context, javaScriptEnabled))
    return session
  }

  fun disposeSession(session: GeckoSession?) {
    if (session == null) return
    session.navigationDelegate = null
    session.progressDelegate = null
    session.contentDelegate = null
    try {
      if (session.isOpen) {
        session.close()
      }
    } catch (t: Throwable) {
      Log.w(TAG, "Failed while closing GeckoSession", t)
    }
  }

  interface SessionCallbacks {
    fun onLocationChange(url: String)
    fun onCanGoBack(canGoBack: Boolean)
    fun onCanGoForward(canGoForward: Boolean)
    fun onPageStart(url: String)
    fun onPageStop(success: Boolean)
    fun onProgressChange(progress: Int)
    fun onSecurityChange(isSecure: Boolean)
    fun onTitleChange(title: String)
    fun onNewTabRequested(uri: String)
    fun onDownloadRequested(uri: String, mimeType: String?, contentLength: Long)
    fun onBlockedScheme(uri: String)
    fun onLoadError(uri: String, errorCode: Int)
    fun onContentProcessTerminated(crashed: Boolean)
  }
}
