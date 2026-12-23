package de.mackerts.telefon

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import de.mackerts.telefon.ui.CallScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class CallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        // Only on a fresh start: after a recreation (e.g. dark mode switching at sunset) the old
        // ANSWER intent is delivered again and would pick up a second, waiting call.
        if (savedInstanceState == null) handle(intent)

        setContent {
            CallScreen(
                onOpenApp = {
                    startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                },
            )
        }

        // Close the screen shortly after the last call ended.
        lifecycleScope.launch {
            CallManager.calls.collectLatest { list ->
                if (list.isEmpty() || list.all { it.state == android.telecom.Call.STATE_DISCONNECTED }) {
                    delay(1200)
                    finishAndRemoveTask()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        CallManager.callUiVisible = true
    }

    override fun onPause() {
        CallManager.callUiVisible = false
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        if (intent?.action == ACTION_ANSWER) CallManager.answer()
    }

    companion object {
        const val ACTION_ANSWER = "de.mackerts.telefon.ANSWER"

        fun intent(ctx: Context) = Intent(ctx, CallActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
    }
}
