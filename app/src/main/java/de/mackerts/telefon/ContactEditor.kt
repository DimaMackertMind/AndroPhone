package de.mackerts.telefon

import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.Context
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Note
import android.provider.ContactsContract.CommonDataKinds.Organization
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.RawContacts

/** One editable phone number / e-mail. [id] is the data row id (null = new). */
data class EditField(val id: Long? = null, val value: String = "", val type: Int)

/**
 * The fields our own contact editor handles. Everything else stored in the
 * contact (addresses, websites, …) is never touched, so nothing gets lost.
 */
data class EditableContact(
    val rawId: Long? = null,
    val nameId: Long? = null,
    val given: String = "",
    val middle: String = "",
    val family: String = "",
    val orgId: Long? = null,
    val company: String = "",
    val phones: List<EditField> = listOf(EditField(type = Phone.TYPE_MOBILE)),
    val emails: List<EditField> = emptyList(),
    val birthdayId: Long? = null,
    /** "TT.MM.JJJJ" or "TT.MM." */
    val birthday: String = "",
    val noteId: Long? = null,
    val note: String = "",
    /** Other parts of the same contact (WhatsApp, Telegram, …) – kept linked after a rename. */
    val linkedRawIds: List<Long> = emptyList(),
) {
    val displayName get() = listOf(given, middle, family).filter { it.isNotBlank() }.joinToString(" ").trim()
}

/** Reads and writes contacts directly in the Google account, so Android syncs them with Google. */
object ContactEditor {
    private const val GOOGLE = "com.google"

    /** The Google account contacts are stored in (the one most contacts already use). */
    fun googleAccount(ctx: Context): String? =
        ctx.contentResolver.query(
            RawContacts.CONTENT_URI, arrayOf(RawContacts.ACCOUNT_NAME),
            "${RawContacts.ACCOUNT_TYPE}=? AND ${RawContacts.DELETED}=0", arrayOf(GOOGLE), null,
        )?.use { c ->
            val counts = HashMap<String, Int>()
            while (c.moveToNext()) c.getString(0)?.let { counts[it] = (counts[it] ?: 0) + 1 }
            counts.maxByOrNull { it.value }?.key
        }

    /** The raw contact to edit: the Google one if there is one. */
    private fun rawIdFor(ctx: Context, contactId: Long): Long? =
        ctx.contentResolver.query(
            RawContacts.CONTENT_URI, arrayOf(RawContacts._ID, RawContacts.ACCOUNT_TYPE),
            "${RawContacts.CONTACT_ID}=? AND ${RawContacts.DELETED}=0", arrayOf(contactId.toString()), null,
        )?.use { c ->
            val list = buildList<Pair<Long, String>> { while (c.moveToNext()) add(c.getLong(0) to (c.getString(1) ?: "")) }
            (list.firstOrNull { it.second == GOOGLE }
                ?: list.firstOrNull { it.second != "com.whatsapp" && it.second != "org.telegram.messenger" }
                ?: list.firstOrNull())?.first
        }

    fun load(ctx: Context, contactId: Long): EditableContact? {
        val rawId = rawIdFor(ctx, contactId) ?: return null
        val linked = ctx.contentResolver.query(
            RawContacts.CONTENT_URI, arrayOf(RawContacts._ID),
            "${RawContacts.CONTACT_ID}=? AND ${RawContacts.DELETED}=0", arrayOf(contactId.toString()), null,
        )?.use { c -> buildList { while (c.moveToNext()) c.getLong(0).takeIf { it != rawId }?.let { add(it) } } }.orEmpty()
        var e = EditableContact(rawId = rawId, phones = emptyList(), linkedRawIds = linked)
        val phones = ArrayList<EditField>(); val emails = ArrayList<EditField>()
        ctx.contentResolver.query(
            Data.CONTENT_URI,
            arrayOf(Data._ID, Data.MIMETYPE, Data.DATA1, Data.DATA2, Data.DATA3, Data.DATA5),
            "${Data.RAW_CONTACT_ID}=?", arrayOf(rawId.toString()), null,
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                when (c.getString(1)) {
                    // StructuredName: DATA2 given, DATA3 family, DATA5 middle
                    StructuredName.CONTENT_ITEM_TYPE -> if (e.nameId == null) e = e.copy(
                        nameId = id, given = c.getString(3) ?: "", family = c.getString(4) ?: "", middle = c.getString(5) ?: "",
                    ).let { if (it.given.isBlank() && it.family.isBlank()) it.copy(given = c.getString(2) ?: "") else it }
                    Phone.CONTENT_ITEM_TYPE -> phones += EditField(id, c.getString(2) ?: "", c.getInt(3))
                    Email.CONTENT_ITEM_TYPE -> emails += EditField(id, c.getString(2) ?: "", c.getInt(3))
                    Organization.CONTENT_ITEM_TYPE -> if (e.orgId == null && !c.getString(2).isNullOrBlank()) e = e.copy(orgId = id, company = c.getString(2) ?: "")
                    Note.CONTENT_ITEM_TYPE -> if (e.noteId == null) e = e.copy(noteId = id, note = c.getString(2) ?: "")
                    Event.CONTENT_ITEM_TYPE -> if (c.getInt(3) == Event.TYPE_BIRTHDAY && e.birthdayId == null) {
                        val b = Birthdays.parse(c.getString(2))
                        // Unknown format: don't touch it (no id = never updated/deleted by us)
                        if (b != null) e = e.copy(birthdayId = id, birthday = "%02d.%02d.%s".format(b.day, b.month, b.year?.toString() ?: ""))
                    }
                }
            }
        }
        return e.copy(phones = phones.ifEmpty { listOf(EditField(type = Phone.TYPE_MOBILE)) }, emails = emails)
    }

    /** "17.05.1990" → "1990-05-17", "17.05." → "--05-17"; null if invalid. */
    fun birthdayToStorage(s: String): String? {
        val m = Regex("""^\s*(\d{1,2})\.(\d{1,2})\.?(\d{4})?\s*$""").find(s) ?: return null
        val d = m.groupValues[1].toInt(); val mo = m.groupValues[2].toInt()
        if (d !in 1..31 || mo !in 1..12) return null
        val y = m.groupValues[3]
        return if (y.isEmpty()) "--%02d-%02d".format(mo, d) else "%s-%02d-%02d".format(y, mo, d)
    }

    /**
     * Saves [e] (new or existing). Returns the contact id, or null on failure.
     * Original = what was loaded, to know which numbers/e-mails were removed.
     */
    fun save(ctx: Context, e: EditableContact, original: EditableContact?): Long? {
        val ops = ArrayList<ContentProviderOperation>()
        val isNew = e.rawId == null
        val raw = e.rawId ?: 0L

        if (isNew) {
            val account = googleAccount(ctx)
            ops += ContentProviderOperation.newInsert(RawContacts.CONTENT_URI)
                .withValue(RawContacts.ACCOUNT_TYPE, if (account != null) GOOGLE else null)
                .withValue(RawContacts.ACCOUNT_NAME, account)
                .build()
        }

        fun insert(mime: String) = ContentProviderOperation.newInsert(Data.CONTENT_URI).let {
            if (isNew) it.withValueBackReference(Data.RAW_CONTACT_ID, 0) else it.withValue(Data.RAW_CONTACT_ID, raw)
        }.withValue(Data.MIMETYPE, mime)
        fun update(id: Long) = ContentProviderOperation.newUpdate(ContentUris.withAppendedId(Data.CONTENT_URI, id))
        fun delete(id: Long) = ContentProviderOperation.newDelete(ContentUris.withAppendedId(Data.CONTENT_URI, id)).build()

        // Name
        val display = e.displayName
        val nameChanged = original == null || e.given != original.given || e.middle != original.middle || e.family != original.family
        if (e.nameId != null && !nameChanged) {
            // unchanged – leave the name row exactly as it is
        } else if (e.nameId != null) {
            ops += update(e.nameId)
                .withValue(StructuredName.GIVEN_NAME, e.given.trim().ifEmpty { null })
                .withValue(StructuredName.MIDDLE_NAME, e.middle.trim().ifEmpty { null })
                .withValue(StructuredName.FAMILY_NAME, e.family.trim().ifEmpty { null })
                .withValue(StructuredName.DISPLAY_NAME, display.ifEmpty { null })
                // Make this the contact's shown name, even when WhatsApp/Telegram parts still carry the old one
                .withValue(Data.IS_PRIMARY, 1).withValue(Data.IS_SUPER_PRIMARY, 1)
                .build()
        } else if (display.isNotEmpty()) {
            ops += insert(StructuredName.CONTENT_ITEM_TYPE)
                .withValue(StructuredName.GIVEN_NAME, e.given.trim().ifEmpty { null })
                .withValue(StructuredName.FAMILY_NAME, e.family.trim().ifEmpty { null })
                .withValue(StructuredName.DISPLAY_NAME, display)
                .withValue(Data.IS_PRIMARY, 1).withValue(Data.IS_SUPER_PRIMARY, 1)
                .build()
        }

        // Single-value fields: company, note, birthday
        fun single(id: Long?, value: String, before: String?, mime: String, build: (ContentProviderOperation.Builder) -> ContentProviderOperation.Builder) {
            if (id != null && value == before) return // unchanged
            when {
                id != null && value.isBlank() -> ops += delete(id)
                id != null -> ops += build(update(id)).build()
                value.isNotBlank() -> ops += build(insert(mime)).build()
            }
        }
        single(e.orgId, e.company, original?.company, Organization.CONTENT_ITEM_TYPE) {
            it.withValue(Organization.COMPANY, e.company.trim()).withValue(Organization.TYPE, Organization.TYPE_WORK)
        }
        single(e.noteId, e.note, original?.note, Note.CONTENT_ITEM_TYPE) { it.withValue(Note.NOTE, e.note.trim()) }
        val bday = birthdayToStorage(e.birthday)
        single(e.birthdayId, if (bday == null) "" else e.birthday, original?.birthday, Event.CONTENT_ITEM_TYPE) {
            it.withValue(Event.START_DATE, bday).withValue(Event.TYPE, Event.TYPE_BIRTHDAY)
        }

        // Lists: phone numbers and e-mails
        fun list(items: List<EditField>, before: List<EditField>, mime: String, valueCol: String, typeCol: String) {
            val keptIds = items.mapNotNull { it.id }.toSet()
            before.mapNotNull { it.id }.filter { it !in keptIds }.forEach { ops += delete(it) }
            items.forEach { f ->
                val v = f.value.trim()
                val old = before.firstOrNull { it.id != null && it.id == f.id }
                if (old != null && old.value.trim() == v && old.type == f.type) return@forEach // unchanged
                when {
                    f.id != null && v.isEmpty() -> ops += delete(f.id)
                    f.id != null -> ops += update(f.id).withValue(valueCol, v).withValue(typeCol, f.type).build()
                    v.isNotEmpty() -> ops += insert(mime).withValue(valueCol, v).withValue(typeCol, f.type).build()
                }
            }
        }
        list(e.phones, original?.phones.orEmpty(), Phone.CONTENT_ITEM_TYPE, Phone.NUMBER, Phone.TYPE)
        list(e.emails, original?.emails.orEmpty(), Email.CONTENT_ITEM_TYPE, Email.ADDRESS, Email.TYPE)

        // Keep WhatsApp/Telegram/… parts joined, otherwise Android splits the contact
        // in two as soon as the name differs.
        if (!isNew && ops.isNotEmpty()) e.linkedRawIds.forEach { other ->
            ops += ContentProviderOperation.newUpdate(ContactsContract.AggregationExceptions.CONTENT_URI)
                .withValue(ContactsContract.AggregationExceptions.TYPE, ContactsContract.AggregationExceptions.TYPE_KEEP_TOGETHER)
                .withValue(ContactsContract.AggregationExceptions.RAW_CONTACT_ID1, raw)
                .withValue(ContactsContract.AggregationExceptions.RAW_CONTACT_ID2, other)
                .build()
        }

        val results = if (ops.isEmpty()) emptyArray()
        else runCatching { ctx.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops) }.getOrElse { return null }
        val rawId = if (isNew) results.firstOrNull()?.uri?.let { ContentUris.parseId(it) } ?: return null else raw
        return ctx.contentResolver.query(
            ContentUris.withAppendedId(RawContacts.CONTENT_URI, rawId), arrayOf(RawContacts.CONTACT_ID), null, null, null,
        )?.use { c -> if (c.moveToFirst()) c.getLong(0) else null }
    }

    /** Deletes the whole contact (synced to Google as deleted). */
    fun delete(ctx: Context, contactId: Long, lookupKey: String?): Boolean = runCatching {
        val uri = if (lookupKey != null) ContactsContract.Contacts.getLookupUri(contactId, lookupKey)
        else ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
        ctx.contentResolver.delete(uri, null, null) > 0
    }.getOrDefault(false)
}

/** Per contact: what the call screen shows when both a video and a photo exist. */
object CallerMedia {
    const val AUTO = 0
    const val VIDEO = 1
    const val PHOTO = 2

    fun mode(ctx: Context, lookupKey: String?): Int =
        lookupKey?.let { ctx.getSharedPreferences("caller_media", Context.MODE_PRIVATE).getInt(it, AUTO) } ?: AUTO

    fun setMode(ctx: Context, lookupKey: String, mode: Int) =
        ctx.getSharedPreferences("caller_media", Context.MODE_PRIVATE).edit().putInt(lookupKey, mode).apply()
}
