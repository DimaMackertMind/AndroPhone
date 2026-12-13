package de.mackerts.telefon

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.provider.CallLog
import android.telecom.TelecomManager

/**
 * Telecom sends SHOW_MISSED_CALLS_NOTIFICATION to the default phone app
 * instead of showing its own (icon-only) notification. We show a nice one
 * with the caller's photo.
 */
class MissedCallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val ctx = context.applicationContext
        when (intent.action) {
            TelecomManager.ACTION_SHOW_MISSED_CALLS_NOTIFICATION -> {
                val count = intent.getIntExtra(TelecomManager.EXTRA_NOTIFICATION_COUNT, 0)
                val number = intent.getStringExtra(TelecomManager.EXTRA_NOTIFICATION_PHONE_NUMBER)
                val pending = goAsync()
                Thread {
                    try { MissedCalls.show(ctx, count, number) } finally { pending.finish() }
                }.start()
            }
        }
    }
}

object MissedCalls {
    private const val CHANNEL = "missed"
    private const val ID = 7

    fun show(ctx: Context, count: Int, number: String?) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (count <= 0) { nm.cancel(ID); return }
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Verpasste Anrufe", NotificationManager.IMPORTANCE_DEFAULT)
        )

        val match = number?.let { ContactRepo.lookup(ctx, it) }
        val who = match?.name ?: number?.takeIf { it.isNotBlank() }?.let(::formatNumber) ?: "Unbekannt"
        val title = if (count == 1) "Verpasster Anruf" else "$count verpasste Anrufe"
        val text = if (count == 1) who else "Zuletzt: $who"

        val open = PendingIntent.getActivity(
            ctx, 10,
            Intent(ctx, MainActivity::class.java).putExtra(MainActivity.EXTRA_SHOW_MISSED, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val b = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_missed)
            .setLargeIcon(Icon.createWithBitmap(avatarBitmap(ctx, match?.name ?: number, match?.photoUri)))
            .setContentTitle(title)
            .setContentText(text)
            .setColor(0xFFFF5C5C.toInt())
            .setCategory(Notification.CATEGORY_MISSED_CALL)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setDeleteIntent(null)

        if (!number.isNullOrBlank()) {
            val callBack = PendingIntent.getBroadcast(
                ctx, 11,
                Intent(ctx, CallActionReceiver::class.java).setAction(CallActionReceiver.ACTION_CALL_BACK)
                    .putExtra(CallActionReceiver.EXTRA_NUMBER, number),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val sms = PendingIntent.getActivity(
                ctx, 12, Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val icon = Icon.createWithResource(ctx, R.drawable.ic_missed)
            b.addAction(Notification.Action.Builder(icon, "Zurückrufen", callBack).build())
            b.addAction(Notification.Action.Builder(icon, "Nachricht", sms).build())
        }
        nm.notify(ID, b.build())
    }

    /** Remove the notification and mark missed calls as seen. */
    fun clear(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java).cancel(ID)
        runCatching { ctx.getSystemService(TelecomManager::class.java).cancelMissedCallsNotification() }
        if (ctx.has(android.Manifest.permission.WRITE_CALL_LOG)) runCatching {
            val v = ContentValues().apply {
                put(CallLog.Calls.NEW, 0)
                put(CallLog.Calls.IS_READ, 1)
            }
            ctx.contentResolver.update(
                CallLog.Calls.CONTENT_URI, v,
                "${CallLog.Calls.TYPE}=? AND (${CallLog.Calls.NEW}=1 OR ${CallLog.Calls.IS_READ}=0)",
                arrayOf(CallLog.Calls.MISSED_TYPE.toString()),
            )
        }
    }
}
