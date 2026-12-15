package net.filltech.smsforwarder.core

data class Rule(
    val id: Long,
    val name: String,
    val senderPattern: String,
    val bodyKeyword: String,
    val destinations: List<String>,
    val isActive: Boolean,
)
