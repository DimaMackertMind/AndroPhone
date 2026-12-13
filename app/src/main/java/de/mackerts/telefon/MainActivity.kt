package de.mackerts.telefon

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import de.mackerts.telefon.ui.PhoneApp

class MainActivity : ComponentActivity() {

    private val refresh = mutableIntStateOf(0)
    private val isDefault = mutableStateOf(true)
    private val dialNumber = mutableStateOf<String?>(null)
    private val showMissed = mutableIntStateOf(0)

    private val roleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        checkRole(); askPermissions()
    }
    private val permRequest = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refresh.intValue++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        Demo.on = intent?.getBooleanExtra("demo", false) == true
        handleIntent(intent)
        checkRole()
        if (!isDefault.value) requestRole() else askPermissions()

        setContent {
            PhoneApp(
                refresh = refresh.intValue,
                isDefault = isDefault.value,
                onRequestDefault = ::requestRole,
                dialNumber = dialNumber.value,
                onDialNumberConsumed = { dialNumber.value = null },
                showMissed = showMissed.intValue,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        checkRole()
        refresh.intValue++
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_SHOW_MISSED, false) == true) showMissed.intValue++
        if (intent?.data?.scheme == "tel") dialNumber.value = intent.data?.schemeSpecificPart ?: ""
        else if (intent?.action == Intent.ACTION_DIAL) dialNumber.value = ""
    }

    private fun checkRole() {
        isDefault.value = getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_DIALER)
    }

    private fun requestRole() {
        val rm = getSystemService(RoleManager::class.java)
        if (rm.isRoleAvailable(RoleManager.ROLE_DIALER) && !rm.isRoleHeld(RoleManager.ROLE_DIALER)) {
            roleRequest.launch(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER))
        }
    }

    private fun askPermissions() {
        val missing = listOf(
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.WRITE_CALL_LOG,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.BLUETOOTH_CONNECT,
        ).filterNot { has(it) }
        if (missing.isNotEmpty()) permRequest.launch(missing.toTypedArray())
    }

    companion object {
        const val EXTRA_SHOW_MISSED = "show_missed"
    }
}
