package net.filltech.smsforwarder.core

fun matchDestinations(rules: List<Rule>, sender: String, body: String): List<String> =
    rules
        .filter { it.isActive }
        .filter { sender.contains(it.senderPattern, ignoreCase = true) }
        .filter { it.bodyKeyword.isBlank() || body.contains(it.bodyKeyword, ignoreCase = true) }
        .flatMap { it.destinations }
        .distinct()
