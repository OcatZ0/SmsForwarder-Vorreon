package net.filltech.smsforwarder.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony

data class InboxSender(val address: String, val label: String)

fun recentInboxSenders(ctx: Context, limit: Int = 20): List<InboxSender> {
    if (ctx.checkSelfPermission(Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) return emptyList()
    val addresses = LinkedHashSet<String>()
    ctx.contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI, arrayOf(Telephony.Sms.ADDRESS), null, null, "${Telephony.Sms.DATE} DESC")?.use { c ->
        while (c.moveToNext() && addresses.size < limit) c.getString(0)?.trim()?.takeIf { it.isNotEmpty() }?.let(addresses::add)
    }
    val canReadContacts = ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    return addresses.map { InboxSender(it, if (canReadContacts) contactName(ctx, it) ?: it else it) }
}

private fun contactName(ctx: Context, address: String): String? {
    if (address.none { it.isDigit() }) return null
    val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(address))
    return runCatching {
        ctx.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull()
}
