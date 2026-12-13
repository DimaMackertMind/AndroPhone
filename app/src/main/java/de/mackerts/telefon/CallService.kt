package de.mackerts.telefon

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.PowerManager
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService

class CallService : InCallService() {

    private val nm by lazy { getSystemService(NotificationManager::class.java) }
    private var proximity: PowerManager.WakeLock? = null
    private var lastNotified: Pair<Call, Int>? = null
    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val announcer by lazy { CallerAnnouncer(this) }
    private var announcedCall: Call? = null
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private val flip by lazy {
        FlipToSilence(this) {
            runCatching { getSystemService(android.telecom.TelecomManager::class.java).silenceRinger() }
            announcer.stop()
            main.removeCallbacksAndMessages(null)
            // short buzz as confirmation
            runCatching {
                getSystemService(android.os.Vibrator::class.java)
                    .vibrate(android.os.VibrationEffect.createPredefined(android.os.VibrationEffect.EFFECT_DOUBLE_CLICK))
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        CallManager.service = this
        createChannels()
    }

    override fun onDestroy() {
        releaseProximity()
        flip.stop()
        main.removeCallbacksAndMessages(null)
        announcer.shutdown()
        worker.execute { nm.cancel(NOTIF_ID) }
        worker.shutdown()
        if (CallManager.service === this) CallManager.service = null
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        // Warm up the caller video's poster frame so the call screen has it immediately
        val number = call.details.handle?.schemeSpecificPart
        if (!number.isNullOrBlank()) worker.execute {
            runCatching {
                val key = ContactRepo.lookup(this, number)?.lookupKey
                CallerVideos.get(this, key)?.let { CallerVideos.frame(it) }
                CallerPhotos.get(this, key)?.let { CallerPhotos.load(it) }
            }
        }
        CallManager.add(call)
        // Show our own call screen right away (works for outgoing calls and,
        // on a locked/off screen, for incoming calls via the full-screen intent).
        runCatching { startActivity(CallActivity.intent(this)) }
    }

    override fun onCallRemoved(call: Call) {
        CallManager.remove(call)
    }

    @Deprecated("Deprecated in API 34, still delivered")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        CallManager.setAudioState(audioState)
        updateProximity()
    }

    /** Invoked by [CallManager] whenever any call changes. */
    fun onCallsChanged(force: Boolean = false) {
        updateProximity()
        val p = CallManager.primary()
        updateAnnouncement(p)
        if (p != null && p.state == Call.STATE_RINGING) flip.start() else flip.stop()
        if (p == null || p.state == Call.STATE_DISCONNECTED) {
            lastNotified = null; worker.execute { nm.cancel(NOTIF_ID) }; return
        }
        val key = p.call to p.state
        if (key == lastNotified && !force) return
        lastNotified = key
        worker.execute {
            // Remove first so a visible heads-up disappears when switching to the quiet variant.
            if (force) nm.cancel(NOTIF_ID)
            // Give the call screen a moment to come up, so no heads-up flashes over it.
            if (p.state == Call.STATE_RINGING && !CallManager.callUiVisible && !force) Thread.sleep(600)
            // State changed meanwhile (answered, ended …)? Then a newer update takes care of it.
            val cur = CallManager.primary()
            if (cur == null || cur.call != p.call || cur.state != p.state) return@execute
            runCatching { nm.notify(NOTIF_ID, buildNotification(p)) }
        }
    }

    // --- caller announcement (text to speech) ---------------------------------

    private fun updateAnnouncement(p: CallInfo?) {
        val ringing = p != null && p.state == Call.STATE_RINGING
        if (!ringing) {
            if (announcedCall != null) { main.removeCallbacksAndMessages(null); announcer.stop(); announcedCall = null }
            return
        }
        if (announcedCall == p!!.call || !AppSettings.announce(this)) return
        announcedCall = p.call
        val call = p.call
        worker.execute {
            val who = runCatching { ContactRepo.lookup(this, p.number)?.name }.getOrNull() ?: "unbekannter Nummer"
            // Say it twice, between the rings
            listOf(1800L, 8000L).forEach { delay ->
                main.postDelayed({
                    if (announcedCall == call && call.details.state == Call.STATE_RINGING) runCatching { announcer.announce(who) }
                }, delay)
            }
        }
    }

    // --- notifications --------------------------------------------------------

    private fun createChannels() {
        nm.createNotificationChannel(
            NotificationChannel(CH_INCOMING, "Eingehende Anrufe", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null) // Telecom plays the ringtone itself
                enableVibration(false)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_ONGOING, "Laufende Anrufe", NotificationManager.IMPORTANCE_DEFAULT).apply {
                setSound(null, null)
                enableVibration(false)
            }
        )
    }

    private fun buildNotification(info: CallInfo): Notification {
        val match = ContactRepo.lookup(this, info.number)
        val title = match?.name ?: info.number.ifBlank { "Unbekannt" }.let(::formatNumber)
        val photo: Bitmap? = match?.photoUri?.let { ContactRepo.loadBitmap(this, it, 256) }
        val person = android.app.Person.Builder()
            .setName(title)
            .apply { photo?.let { setIcon(Icon.createWithBitmap(it)) } }
            .setImportant(true)
            .build()

        val open = PendingIntent.getActivity(
            this, 0, CallActivity.intent(this), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return if (info.state == Call.STATE_RINGING) {
            val answer = PendingIntent.getActivity(
                this, 1, CallActivity.intent(this).setAction(CallActivity.ACTION_ANSWER),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            // While our full-screen call UI is showing, use a quiet channel: no heads-up on top of it.
            Notification.Builder(this, if (CallManager.callUiVisible) CH_ONGOING else CH_INCOMING)
                .setSmallIcon(R.drawable.ic_launcher_fg)
                .setContentIntent(open)
                .setFullScreenIntent(open, true)
                .setCategory(Notification.CATEGORY_CALL)
                .setOngoing(true)
                .setStyle(Notification.CallStyle.forIncomingCall(person, broadcast(CallActionReceiver.ACTION_DECLINE, 2), answer))
                .build()
        } else {
            val status = when (info.state) {
                Call.STATE_DIALING, Call.STATE_CONNECTING -> "Wählen …"
                Call.STATE_HOLDING -> "Gehalten"
                else -> "Laufender Anruf"
            }
            Notification.Builder(this, CH_ONGOING)
                .setSmallIcon(R.drawable.ic_launcher_fg)
                .setContentTitle(title)
                .setContentText(status)
                .setContentIntent(open)
                .setCategory(Notification.CATEGORY_CALL)
                .setOngoing(true)
                .setColorized(true)
                .setColor(0xFF34C759.toInt())
                .apply {
                    if (info.state == Call.STATE_ACTIVE && info.connectTimeMillis > 0) {
                        setUsesChronometer(true); setWhen(info.connectTimeMillis); setShowWhen(true)
                    }
                }
                .addAction(
                    Notification.Action.Builder(
                        Icon.createWithResource(this, R.drawable.ic_launcher_fg), "Auflegen",
                        broadcast(CallActionReceiver.ACTION_HANGUP, 3)
                    ).build()
                )
                .build()
        }
    }

    private fun broadcast(action: String, code: Int) = PendingIntent.getBroadcast(
        this, code, Intent(this, CallActionReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    // --- proximity sensor -----------------------------------------------------

    @Suppress("DEPRECATION")
    private fun updateProximity() {
        val p = CallManager.primary()
        val route = CallManager.audio.value?.route ?: CallAudioState.ROUTE_EARPIECE
        val wantLock = p != null &&
            (p.state == Call.STATE_ACTIVE || p.state == Call.STATE_DIALING || p.state == Call.STATE_CONNECTING) &&
            route == CallAudioState.ROUTE_EARPIECE
        if (wantLock) {
            if (proximity == null) {
                val pm = getSystemService(PowerManager::class.java)
                if (pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
                    proximity = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "telefon:proximity")
                        .apply { acquire(4 * 60 * 60 * 1000L) }
                }
            }
        } else releaseProximity()
    }

    private fun releaseProximity() {
        proximity?.let { if (it.isHeld) it.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY) }
        proximity = null
    }

    companion object {
        private const val CH_INCOMING = "incoming"
        private const val CH_ONGOING = "ongoing"
        private const val NOTIF_ID = 42
    }
}
