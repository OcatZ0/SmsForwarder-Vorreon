package net.filltech.smsforwarder.data

enum class DestinationStatus { PENDING, SENT, QUEUED, FAILED }

data class HistoryEntry(
    val id: Long,
    val sender: String,
    val body: String,
    val receivedAt: Long,
    val statuses: Map<String, DestinationStatus>,
)
