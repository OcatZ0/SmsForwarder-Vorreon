package net.filltech.smsforwarder.sms

import org.junit.Assert.assertEquals
import org.junit.Test

class SmsPartsTest {
    @Test fun mergeParts_joinsPerSenderInOrder() {
        val parts = listOf(SmsPart("BCA", "OTP 12", 5), SmsPart("BCA", "3456", 6), SmsPart("XL", "Hai", 7))
        assertEquals(listOf(SmsPart("BCA", "OTP 123456", 5), SmsPart("XL", "Hai", 7)), mergeParts(parts))
    }
}
