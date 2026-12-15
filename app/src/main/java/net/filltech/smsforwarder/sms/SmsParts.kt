package net.filltech.smsforwarder.sms

data class SmsPart(val sender: String, val body: String, val timestamp: Long)

// A long SMS arrives as several PDUs from the same sender in one broadcast.
fun mergeParts(parts: List<SmsPart>): List<SmsPart> =
    parts.groupBy { it.sender }.map { (sender, group) ->
        SmsPart(sender, group.joinToString("") { it.body }, group.minOf { it.timestamp })
    }
