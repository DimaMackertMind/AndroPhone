package de.mackerts.telefon

import android.content.Context
import android.telephony.TelephonyManager
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale

/**
 * Warning (never blocking) for unknown callers:
 *  - PhoneBlock (https://phoneblock.net, free community spam database).
 *    With a free API token only the SHA-1 hash of the number is sent; without one the number itself.
 *  - Foreign numbers: offline hint with the country name.
 */
object SpamCheck {
    private const val PREFS = "spamcheck"
    private const val API = "https://phoneblock.net/phoneblock/api"
    private const val UA = "AndroPhone/1.0 (Android dialer; +phoneblock-lookup)"
    private const val TTL = 6 * 3_600_000L

    data class Verdict(val votes: Int, val rating: String) {
        val isSpam get() = votes >= 2 && rating != "A_LEGITIMATE"
        val label: String get() = when (rating) {
            "B_MISSED" -> "Unerwünscht"
            "C_PING" -> "Lockanruf"
            "D_POLL" -> "Umfrage"
            "E_ADVERTISING" -> "Werbung"
            "F_GAMBLE" -> "Gewinnspiel"
            "G_FRAUD" -> "Betrug"
            else -> "Spam"
        }
    }

    data class Result(val verdict: Verdict?, val countryName: String?)

    // ---------- settings ----------
    fun enabled(ctx: Context) = ctx.getSharedPreferences(PREFS, 0).getBoolean("on", true)
    fun setEnabled(ctx: Context, on: Boolean) = ctx.getSharedPreferences(PREFS, 0).edit().putBoolean("on", on).apply()
    fun token(ctx: Context): String = ctx.getSharedPreferences(PREFS, 0).getString("token", "") ?: ""
    fun setToken(ctx: Context, t: String) {
        ctx.getSharedPreferences(PREFS, 0).edit().putString("token", t.trim()).apply()
        cache.clear()
    }

    private val cache = HashMap<String, Pair<Long, Verdict?>>()

    /** Blocking call – run on a background thread. Never throws. */
    fun check(ctx: Context, rawNumber: String): Result {
        if (rawNumber.isBlank() || Demo.on) return Result(null, null)
        val home = homeCode(ctx)
        val e164 = toE164(rawNumber, home) ?: return Result(null, null)
        val code = callingCode(e164)
        val foreign = code != null && code != home
        val country = if (foreign) countryName(code!!) else null
        val verdict = if (enabled(ctx)) lookup(ctx, e164) else null
        return Result(verdict, country)
    }

    private fun lookup(ctx: Context, e164: String): Verdict? {
        synchronized(cache) {
            cache[e164]?.let { (t, v) -> if (System.currentTimeMillis() - t < TTL) return v }
        }
        val token = token(ctx)
        val url = if (token.isNotEmpty()) "$API/check?sha1=${sha1(e164)}"
        else "$API/num/${URLEncoder.encode(e164, "UTF-8")}?format=json"
        val v = runCatching {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 2500; c.readTimeout = 2500
            c.setRequestProperty("User-Agent", UA)
            c.setRequestProperty("Accept", "application/json")
            if (token.isNotEmpty()) c.setRequestProperty("Authorization", "Bearer $token")
            try {
                if (c.responseCode == 404) return@runCatching Verdict(0, "A_LEGITIMATE")
                if (c.responseCode != 200) return@runCatching null
                val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                if (j.optBoolean("whiteListed")) Verdict(0, "A_LEGITIMATE")
                else Verdict(j.optInt("votes", 0), j.optString("rating", "A_LEGITIMATE"))
            } finally { c.disconnect() }
        }.getOrNull()
        if (v != null) synchronized(cache) { cache[e164] = System.currentTimeMillis() to v }
        return v
    }

    private fun sha1(s: String) =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02X".format(it) }

    // ---------- country codes (offline) ----------
    private fun homeCode(ctx: Context): String {
        val tm = ctx.getSystemService(TelephonyManager::class.java)
        val iso = (tm?.simCountryIso?.takeIf { it.isNotBlank() } ?: tm?.networkCountryIso ?: Locale.getDefault().country)
            .uppercase(Locale.ROOT)
        return isoToCode[iso] ?: "49"
    }

    /** "+43 664 …", "0043…", "0664…" (national) → "+43664…" */
    fun toE164(raw: String, homeCode: String): String? {
        val d = raw.filter { it.isDigit() || it == '+' }
        return when {
            d.startsWith("+") -> d
            d.startsWith("00") -> "+" + d.drop(2)
            d.startsWith("0") -> "+$homeCode" + d.drop(1)
            d.length >= 6 -> "+$homeCode$d"
            else -> null
        }?.takeIf { it.length >= 8 }
    }

    private fun callingCode(e164: String): String? {
        val digits = e164.drop(1)
        for (len in 1..3) codeToIso[digits.take(len)]?.let { return digits.take(len) }
        return null
    }

    private fun countryName(code: String): String =
        codeToIso[code]?.let { Locale("", it).getDisplayCountry(Locale.GERMAN) }?.takeIf { it.isNotBlank() } ?: "Ausland"

    private val isoToCode = mapOf(
        "DE" to "49", "AT" to "43", "CH" to "41", "LI" to "423", "NL" to "31", "BE" to "32", "LU" to "352",
        "FR" to "33", "IT" to "39", "ES" to "34", "PT" to "351", "GB" to "44", "IE" to "353", "DK" to "45",
        "SE" to "46", "NO" to "47", "FI" to "358", "IS" to "354", "PL" to "48", "CZ" to "420", "SK" to "421",
        "HU" to "36", "SI" to "386", "HR" to "385", "BA" to "387", "RS" to "381", "ME" to "382", "MK" to "389",
        "AL" to "355", "GR" to "30", "BG" to "359", "RO" to "40", "MD" to "373", "UA" to "380", "BY" to "375",
        "RU" to "7", "LT" to "370", "LV" to "371", "EE" to "372", "TR" to "90", "CY" to "357", "MT" to "356",
        "US" to "1", "MX" to "52", "BR" to "55", "AR" to "54", "CL" to "56", "CO" to "57", "PE" to "51",
        "VE" to "58", "IN" to "91", "PK" to "92", "BD" to "880", "LK" to "94", "NP" to "977", "CN" to "86",
        "HK" to "852", "TW" to "886", "JP" to "81", "KR" to "82", "VN" to "84", "TH" to "66", "MY" to "60",
        "SG" to "65", "ID" to "62", "PH" to "63", "AU" to "61", "NZ" to "64", "ZA" to "27", "NG" to "234",
        "GH" to "233", "KE" to "254", "EG" to "20", "MA" to "212", "DZ" to "213", "TN" to "216", "LY" to "218",
        "IL" to "972", "PS" to "970", "JO" to "962", "LB" to "961", "SY" to "963", "IQ" to "964", "IR" to "98",
        "SA" to "966", "AE" to "971", "QA" to "974", "KW" to "965", "BH" to "973", "OM" to "968", "YE" to "967",
        "AF" to "93", "GE" to "995", "AM" to "374", "AZ" to "994", "KZ" to "7", "UZ" to "998", "SN" to "221",
        "CI" to "225", "CM" to "237", "ET" to "251", "TZ" to "255", "UG" to "256", "XK" to "383",
    )
    private val codeToIso: Map<String, String> =
        isoToCode.entries.filter { it.key != "KZ" }.associate { it.value to it.key }
}
