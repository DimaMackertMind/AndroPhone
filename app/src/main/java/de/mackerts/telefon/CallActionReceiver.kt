package de.mackerts.telefon

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DECLINE -> CallManager.decline()
            ACTION_HANGUP -> CallManager.hangup()
            // Not exported: only our own notification can trigger this.
            ACTION_CALL -> {
                val id = intent.getIntExtra("notif", 0)
                if (id != 0) context.getSystemService(android.app.NotificationManager::class.java).cancel(id)
                intent.getStringExtra(EXTRA_NUMBER)?.let { Dialer.call(context, it) }
            }
            ACTION_CALL_BACK -> {
                MissedCalls.clear(context)
                intent.getStringExtra(EXTRA_NUMBER)?.let { Dialer.call(context, it) }
            }
        }
    }

    companion object {
        const val ACTION_DECLINE = "de.mackerts.telefon.DECLINE"
        const val ACTION_HANGUP = "de.mackerts.telefon.HANGUP"
        const val ACTION_CALL_BACK = "de.mackerts.telefon.CALL_BACK"
        const val ACTION_CALL = "de.mackerts.telefon.CALL"
        const val EXTRA_NUMBER = "number"
    }
}
