package de.mackerts.telefon

import android.annotation.SuppressLint
import android.content.Context
import android.telephony.TelephonyManager

/**
 * Codes the dialer handles itself as you type, like the Google phone app:
 *  *#06#            → IMEI
 *  *#*#1234#*#*     → hidden service menus (sent to the system / apps)
 * USSD and network codes (*100#, **21*…#, *#43#) are sent with the call button
 * and handled by Android's telephony (it shows the answer).
 */
object SpecialCodes {
    sealed interface Result {
        data class Imei(val values: List<String>) : Result
        data object Handled : Result
    }

    private val secret = Regex("""^\*#\*#(\d+)#\*#\*$""")

    fun check(ctx: Context, input: String): Result? {
        val tm = ctx.getSystemService(TelephonyManager::class.java) ?: return null
        secret.find(input)?.let { m ->
            // Allowed for the default phone app
            runCatching { tm.sendDialerSpecialCode(m.groupValues[1]) }
            return Result.Handled
        }
        if (input == "*#06#") return Result.Imei(imeis(tm))
        return null
    }

    /** Empty if Android doesn't hand the IMEI to apps (only system apps may read it). */
    @SuppressLint("MissingPermission", "HardwareIds")
    private fun imeis(tm: TelephonyManager): List<String> =
        (0 until tm.activeModemCount.coerceAtLeast(1)).mapNotNull { slot ->
            runCatching { tm.getImei(slot) }.getOrNull()?.takeIf { it.isNotBlank() }
        }
}
