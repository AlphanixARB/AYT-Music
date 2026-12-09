package com.alphanix.aym

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.os.Binder
import android.os.IBinder
import android.os.PowerManager
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media.app.NotificationCompat.MediaStyle
import androidx.media.session.MediaButtonReceiver
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MusicPlaybackService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): MusicPlaybackService = this@MusicPlaybackService
    }

    private val binder = LocalBinder()
    private lateinit var mediaSession: MediaSessionCompat
    private var wakeLock: PowerManager.WakeLock? = null

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private var currentArtworkUrl: String = ""
    private var currentArtworkBitmap: Bitmap? = null

    private var currentTitle: String = "AYT Music"
    private var currentArtist: String = "آماده پخش"
    private var isPlaying: Boolean = false
    private var currentDuration: Long = 0L
    private var currentPosition: Long = 0L

    var onMediaCommand: ((String) -> Unit)? = null

    companion object {
        const val CHANNEL_ID = "ayt_playback_channel"
        const val NOTIFICATION_ID = 2001
        const val ACTION_PLAY_PAUSE = "com.alphanix.aym.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.alphanix.aym.ACTION_NEXT"
        const val ACTION_PREV = "com.alphanix.aym.ACTION_PREV"
    }

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                onMediaCommand?.invoke("window.__aymControl.pause()")
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startAsMediaForegroundService()

        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AYT::PlaybackWakeLock").apply {
                setReferenceCounted(false)
                acquire(12 * 60 * 60 * 1000L)
            }
        } catch (_: Exception) {
        }

        try {
            setupMediaSession()
        } catch (_: Exception) {
        }

        try {
            ContextCompat.registerReceiver(
                this,
                noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        } catch (_: Exception) {
        }
    }

    private fun startAsMediaForegroundService() {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )
    }

    @Suppress("DEPRECATION")
    private fun setupMediaSession() {
        mediaSession = MediaSessionCompat(this, "AYTMediaSession").apply {
            setFlags(
                MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                        MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
            )
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    isPlaying = true
                    updateMediaSessionState()
                    notifyNotification()
                    onMediaCommand?.invoke("window.__aymControl.play()")
                }

                override fun onPause() {
                    isPlaying = false
                    updateMediaSessionState()
                    notifyNotification()
                    onMediaCommand?.invoke("window.__aymControl.pause()")
                }

                override fun onSkipToNext() {
                    onMediaCommand?.invoke("window.__aymControl.next()")
                }

                override fun onSkipToPrevious() {
                    onMediaCommand?.invoke("window.__aymControl.previous()")
                }

                override fun onSeekTo(pos: Long) {
                    currentPosition = pos.coerceAtLeast(0L)
                    updateMediaSessionState()
                    notifyNotification()
                    onMediaCommand?.invoke("window.__aymControl.seekTo($currentPosition)")
                }
            })
            isActive = true
        }
    }

    fun updatePlaybackState(
        title: String,
        artist: String,
        artworkUrl: String,
        playing: Boolean,
        duration: Long,
        position: Long
    ) {
        val safeTitle = if (title.isNotBlank()) title else "AYT Music"
        val trackChanged = safeTitle != currentTitle || artist != currentArtist

        currentTitle = safeTitle
        currentArtist = artist
        isPlaying = playing
        currentDuration = duration.coerceAtLeast(0L)
        currentPosition = if (trackChanged && position > currentDuration && currentDuration > 0L) {
            0L
        } else {
            position.coerceAtLeast(0L)
        }

        if (artworkUrl.isNotEmpty() && artworkUrl != currentArtworkUrl) {
            currentArtworkUrl = artworkUrl
            fetchArtworkAsync(artworkUrl)
        }

        updateMediaSessionState()
        notifyNotification()
    }

    private fun notifyNotification() {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
    }

    private fun updateMediaSessionState() {
        if (!::mediaSession.isInitialized) return
        mediaSession.isActive = true

        val state = if (isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
        val speed = if (isPlaying) 1.0f else 0.0f
        val actions = PlaybackStateCompat.ACTION_PLAY or
                PlaybackStateCompat.ACTION_PAUSE or
                PlaybackStateCompat.ACTION_PLAY_PAUSE or
                PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                PlaybackStateCompat.ACTION_SEEK_TO

        mediaSession.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(actions)
                .setState(state, currentPosition, speed)
                .build()
        )

        val metaBuilder = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, currentTitle)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, currentArtist)
            .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, currentDuration)

        currentArtworkBitmap?.let {
            metaBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, it)
            metaBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON, it)
        }

        mediaSession.setMetadata(metaBuilder.build())
    }

    private fun fetchArtworkAsync(urlStr: String) {
        ioExecutor.execute {
            try {
                val conn = URL(urlStr).openConnection() as HttpURLConnection
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                conn.doInput = true
                conn.connect()
                val bmp = BitmapFactory.decodeStream(conn.inputStream)
                if (bmp != null) {
                    currentArtworkBitmap = bmp
                    updateMediaSessionState()
                    notifyNotification()
                }
            } catch (_: Exception) {}
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val prevPending = PendingIntent.getService(
            this, 1,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_PREV),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val playPausePending = PendingIntent.getService(
            this, 2,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_PLAY_PAUSE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val nextPending = PendingIntent.getService(
            this, 3,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_NEXT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val playPauseIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val playPauseLabel = if (isPlaying) "Pause" else "Play"

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(currentTitle)
            .setContentText(currentArtist)
            .setSubText("AYT Music")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setLargeIcon(currentArtworkBitmap)
            .setContentIntent(openIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(isPlaying)
            .addAction(android.R.drawable.ic_media_previous, "Previous", prevPending)
            .addAction(playPauseIcon, playPauseLabel, playPausePending)
            .addAction(android.R.drawable.ic_media_next, "Next", nextPending)

        if (::mediaSession.isInitialized) {
            builder.setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
        }

        return builder.build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (::mediaSession.isInitialized) {
            MediaButtonReceiver.handleIntent(mediaSession, intent)
        }
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> onMediaCommand?.invoke("window.__aymControl.toggle()")
            ACTION_NEXT -> onMediaCommand?.invoke("window.__aymControl.next()")
            ACTION_PREV -> onMediaCommand?.invoke("window.__aymControl.previous()")
        }
        return START_STICKY
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "AYT Music Playback",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "کنترل پخش موسیقی در پس‌زمینه و صفحه قفل"
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(noisyReceiver)
        } catch (_: Exception) {}
        if (::mediaSession.isInitialized) {
            mediaSession.isActive = false
            mediaSession.release()
        }
        ioExecutor.shutdownNow()
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder = binder
}