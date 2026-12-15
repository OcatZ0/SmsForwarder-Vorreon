package net.filltech.smsforwarder.core

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

fun formatForward(sender: String, body: String, receivedAt: Long, zone: ZoneId): String {
    val time = Instant.ofEpochMilli(receivedAt).atZone(zone).format(timeFormat)
    return "SMS dari $sender ($time):\n$body"
}
