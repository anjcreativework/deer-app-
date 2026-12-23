package com.example.media

import android.content.Intent
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class RadioPlaybackService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val audioPlayer = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
        }
        player = audioPlayer
        mediaSession = MediaSession.Builder(this, audioPlayer).build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                val url = intent.getStringExtra(EXTRA_URL).orEmpty()
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "DEER Radio" }
                val logo = intent.getStringExtra(EXTRA_LOGO).orEmpty()
                if (url.startsWith("https://")) {
                    player?.apply {
                        setMediaItem(
                            MediaItem.Builder()
                                .setUri(url)
                                .setMimeType(if (url.contains("thestreamtech.com", true)) "audio/aac" else "audio/mpeg")
                                .setMediaMetadata(
                                    MediaMetadata.Builder()
                                        .setTitle(title)
                                        .setArtist("DEER FM Radio")
                                        .setArtworkUri(logo.takeIf { it.startsWith("https://") }?.let(android.net.Uri::parse))
                                        .build()
                                ).build()
                        )
                        prepare()
                        play()
                    }
                }
            }
            ACTION_STOP -> {
                player?.stop()
                stopSelf()
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        mediaSession?.release()
        player?.release()
        mediaSession = null
        player = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY = "com.example.deer.action.PLAY_RADIO"
        const val ACTION_STOP = "com.example.deer.action.STOP_RADIO"
        const val EXTRA_URL = "stream_url"
        const val EXTRA_TITLE = "station_title"
        const val EXTRA_LOGO = "station_logo"
    }
}
