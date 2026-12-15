package net.filltech.smsforwarder.data

import net.filltech.smsforwarder.core.Rule
import org.junit.Assert.assertEquals
import org.junit.Test

class JsonCodecTest {
    @Test fun rules_roundTrip() {
        val rules = listOf(
            Rule(1, "BCA", "bca", "", listOf("6281111111111", "6282222222222"), true),
            Rule(2, "OTP \"x\"", "", "otp", listOf("6283333333333"), false),
        )
        assertEquals(rules, JsonCodec.rulesFromJson(JsonCodec.rulesToJson(rules)))
    }

    @Test fun history_roundTrip() {
        val history = listOf(
            HistoryEntry(7, "BCA", "OTP 1\nbaris 2", 1700000000000, mapOf(
                "6281111111111" to DestinationStatus.SENT,
                "6282222222222" to DestinationStatus.FAILED,
            )),
        )
        assertEquals(history, JsonCodec.historyFromJson(JsonCodec.historyToJson(history)))
    }
}
