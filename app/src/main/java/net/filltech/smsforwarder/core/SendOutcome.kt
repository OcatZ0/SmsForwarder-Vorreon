package net.filltech.smsforwarder.core

enum class SendOutcome { SENT, QUEUED, RETRY, FAILED }

// 502/504 may already have reached WhatsApp, so retrying them risks a duplicate OTP.
fun classifyStatus(code: Int?): SendOutcome = when (code) {
    200 -> SendOutcome.SENT
    202 -> SendOutcome.QUEUED
    null, 400, 404, 429, 500, 503 -> SendOutcome.RETRY
    else -> SendOutcome.FAILED
}
