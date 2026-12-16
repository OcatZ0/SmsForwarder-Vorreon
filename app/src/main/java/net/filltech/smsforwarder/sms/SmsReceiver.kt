package net.filltech.smsforwarder.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import net.filltech.smsforwarder.data.Settings
import kotlin.concurrent.thread
import net.filltech.smsforwarder.core.formatForward
import net.filltech.smsforwarder.core.matchDestinations
import net.filltech.smsforwarder.data.DestinationStatus
import net.filltech.smsforwarder.data.HistoryEntry
import net.filltech.smsforwarder.data.Store
import net.filltech.smsforwarder.send.enqueueForward

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            .map { SmsPart(it.displayOriginatingAddress ?: "", it.displayMessageBody ?: "", it.timestampMillis) }
        val pending = goAsync()
        val ctx = context.applicationContext
        thread {
            try {
                val merged = mergeParts(parts)
                merged.lastOrNull()?.let { Settings(ctx).lastSms = "${it.sender}, ${DateTimeFormatter.ofPattern("dd/MM HH:mm").format(Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()))}" }
                val rules = Store.rules(ctx)
                merged.forEach { sms ->
                    // The SMS app shows the contact name, so users often type that instead of the number.
                    val name = contactName(ctx, sms.sender)
                    val destinations = (matchDestinations(rules, sms.sender, sms.body) + name?.let { matchDestinations(rules, it, sms.body) }.orEmpty()).distinct()
                    if (destinations.isEmpty()) return@forEach
                    val from = name?.let { "$it (${sms.sender})" } ?: sms.sender
                    val historyId = System.nanoTime()
                    // An unreadable history must not stop the forward itself.
                    runCatching { Store.addHistory(ctx, HistoryEntry(historyId, from, sms.body, sms.timestamp, destinations.associateWith { DestinationStatus.PENDING })) }
                    val message = formatForward(from, sms.body, sms.timestamp, ZoneId.systemDefault())
                    destinations.forEach { enqueueForward(ctx, historyId, it, message) }
                }
            } catch (e: Exception) {
                // Rules file unreadable: nothing can be matched, but the receiver must not crash the app.
            } finally {
                pending.finish()
            }
        }
    }
}
