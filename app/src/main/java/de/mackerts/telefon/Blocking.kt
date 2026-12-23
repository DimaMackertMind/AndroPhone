package de.mackerts.telefon

import android.content.ContentValues
import android.content.Context
import android.provider.BlockedNumberContract
import android.provider.BlockedNumberContract.BlockedNumbers
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telephony.PhoneNumberUtils

data class BlockedEntry(val id: Long, val number: String)

/**
 * Uses Android's own block list. Numbers on it are rejected by the system
 * before the phone even rings (also SMS). Only the default phone app may
 * read/write it – which we are.
 */
object Blocklist {

    fun available(ctx: Context) = runCatching { BlockedNumberContract.canCurrentUserBlockNumbers(ctx) }.getOrDefault(false)

    fun all(ctx: Context): List<BlockedEntry> = runCatching {
        ctx.contentResolver.query(
            BlockedNumbers.CONTENT_URI,
            arrayOf(BlockedNumbers.COLUMN_ID, BlockedNumbers.COLUMN_ORIGINAL_NUMBER),
            null, null, "${BlockedNumbers.COLUMN_ID} DESC",
        )?.use { c ->
            buildList { while (c.moveToNext()) add(BlockedEntry(c.getLong(0), c.getString(1) ?: "")) }
        } ?: emptyList()
    }.getOrDefault(emptyList())

    fun isBlocked(list: List<BlockedEntry>, number: String) =
        number.isNotBlank() && list.any { PhoneNumberUtils.areSamePhoneNumber(it.number, number, "DE") }

    fun block(ctx: Context, number: String): Boolean = runCatching {
        if (number.isBlank()) return false
        val v = ContentValues().apply { put(BlockedNumbers.COLUMN_ORIGINAL_NUMBER, number) }
        ctx.contentResolver.insert(BlockedNumbers.CONTENT_URI, v) != null
    }.getOrDefault(false)

    fun unblock(ctx: Context, number: String) {
        runCatching { BlockedNumberContract.unblock(ctx, number) }
        // also remove entries stored in a different format (+49… vs 0…)
        all(ctx).filter { PhoneNumberUtils.areSamePhoneNumber(it.number, number, "DE") }.forEach { e ->
            runCatching {
                ctx.contentResolver.delete(BlockedNumbers.CONTENT_URI, "${BlockedNumbers.COLUMN_ID}=?", arrayOf(e.id.toString()))
            }
        }
    }
}

/** Simple on/off switches for the spam protection. */
object SpamSettings {
    private const val PREFS = "spam"
    fun blockHidden(ctx: Context) = ctx.getSharedPreferences(PREFS, 0).getBoolean("block_hidden", false)
    fun silenceUnknown(ctx: Context) = ctx.getSharedPreferences(PREFS, 0).getBoolean("silence_unknown", false)
    fun setBlockHidden(ctx: Context, v: Boolean) = ctx.getSharedPreferences(PREFS, 0).edit().putBoolean("block_hidden", v).apply()
    fun setSilenceUnknown(ctx: Context, v: Boolean) = ctx.getSharedPreferences(PREFS, 0).edit().putBoolean("silence_unknown", v).apply()
}

/**
 * Telecom asks the default phone app about every incoming call.
 * Rules: hidden numbers → reject (optional), unknown numbers → silent (optional).
 */
class SpamScreeningService : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        if (details.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(details, CallResponse.Builder().build()); return
        }
        val ctx = applicationContext
        Thread {
            val number = details.handle?.schemeSpecificPart.orEmpty()
            val response = CallResponse.Builder()
            // Any error → let the call through normally (never leave Telecom waiting)
            if (runCatching { decide(ctx, number, response) }.isFailure) response.setDisallowCall(false).setSilenceCall(false)
            runCatching { respondToCall(details, response.build()) }
        }.start()
    }

    private fun decide(ctx: android.content.Context, number: String, response: CallResponse.Builder) {
            when {
                number.isBlank() && SpamSettings.blockHidden(ctx) ->
                    response.setDisallowCall(true).setRejectCall(true).setSkipNotification(true)
                number.isNotBlank() && SpamSettings.silenceUnknown(ctx) && ContactRepo.lookup(ctx, number) == null ->
                    response.setSilenceCall(true)
                // Quiet hours: only favourites ring
                AppSettings.inQuietHours(ctx) && ContactRepo.lookup(ctx, number)?.starred != true ->
                    response.setSilenceCall(true)
            }
    }
}
