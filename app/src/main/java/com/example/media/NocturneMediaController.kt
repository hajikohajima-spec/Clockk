package com.example.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NowPlayingState(
    val title: String = "",
    val artist: String = "",
    val albumArt: Bitmap? = null,
    val isPlaying: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val hasActiveSession: Boolean = false
)

/**
 * Allows Nocturne to read active system media sessions (Spotify, YouTube Music, etc.)
 * to display the real track title, artist, album art, and playback state.
 */
class NocturneMediaListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        NocturneMediaController.refresh(this)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NocturneMediaController.refresh(this)
    }
}

object NocturneMediaController {

    private val _state = MutableStateFlow(NowPlayingState())
    val state: StateFlow<NowPlayingState> = _state.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var listenerRegistered = false

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushFromController(activeController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushFromController(activeController)
        }

        override fun onSessionDestroyed() {
            activeController = null
            _state.value = _state.value.copy(
                title = "",
                artist = "",
                albumArt = null,
                isPlaying = false,
                hasActiveSession = false
            )
        }
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            attachBestController(controllers)
        }

    fun hasNotificationAccess(context: Context): Boolean {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return flat.contains(context.packageName)
    }

    fun openNotificationAccessSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun refresh(context: Context) {
        val appCtx = context.applicationContext
        val granted = hasNotificationAccess(appCtx)
        if (!granted) {
            detachCurrent()
            _state.value = NowPlayingState(hasNotificationAccess = false)
            return
        }

        val component = ComponentName(appCtx, NocturneMediaListenerService::class.java)
        val mgr = appCtx.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            ?: return
        mediaSessionManager = mgr

        runCatching {
            if (!listenerRegistered) {
                mgr.addOnActiveSessionsChangedListener(sessionsChangedListener, component, mainHandler)
                listenerRegistered = true
            }
            attachBestController(mgr.getActiveSessions(component))
        }.onFailure {
            _state.value = NowPlayingState(hasNotificationAccess = true, hasActiveSession = false)
        }
    }

    private fun attachBestController(controllers: List<MediaController>?) {
        val best = controllers
            ?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers?.firstOrNull()

        if (best?.sessionToken != activeController?.sessionToken) {
            runCatching { activeController?.unregisterCallback(controllerCallback) }
            activeController = best
            runCatching { best?.registerCallback(controllerCallback, mainHandler) }
        }
        pushFromController(best)
    }

    private fun detachCurrent() {
        runCatching { activeController?.unregisterCallback(controllerCallback) }
        activeController = null
        if (listenerRegistered) {
            runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener) }
            listenerRegistered = false
        }
    }

    private fun pushFromController(controller: MediaController?) {
        if (controller == null) {
            _state.value = NowPlayingState(hasNotificationAccess = true, hasActiveSession = false)
            return
        }
        val meta = controller.metadata
        val pb = controller.playbackState
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            .orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            .orEmpty()
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val playing = pb?.state == PlaybackState.STATE_PLAYING

        _state.value = NowPlayingState(
            title = title,
            artist = artist,
            albumArt = art,
            isPlaying = playing,
            hasNotificationAccess = true,
            hasActiveSession = true
        )
    }

    fun playPause(context: Context) {
        val ctrl = activeController
        if (ctrl != null) {
            val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
            if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
        } else {
            dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
    }

    fun skipNext(context: Context) {
        val ctrl = activeController
        if (ctrl != null) {
            ctrl.transportControls.skipToNext()
        } else {
            dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    fun skipPrevious(context: Context) {
        val ctrl = activeController
        if (ctrl != null) {
            ctrl.transportControls.skipToPrevious()
        } else {
            dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    private fun dispatchMediaKey(context: Context, keyCode: Int) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val now = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }
}
