package net.filltech.smsforwarder.core

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {
    @Test fun isNewerVersion_compares() {
        assertTrue(isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(isNewerVersion("v1.10.0", "1.9.9"))
        assertTrue(isNewerVersion("v2", "1.9.9"))
        assertFalse(isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(isNewerVersion("v1.0", "1.0.0"))
        assertFalse(isNewerVersion("v0.9.0", "1.0.0"))
    }

    @Test fun normalizePhone_formats() {
        assertEquals("6281234567890", normalizePhone("+62 812-3456-7890"))
        assertEquals("6281234567890", normalizePhone("081234567890"))
        assertEquals("6281234567890", normalizePhone("6281234567890"))
        assertEquals("6281234567890", normalizePhone("62 0812 3456 7890"))
        assertNull(normalizePhone("0812"))
        assertNull(normalizePhone("12345678901"))
        assertNull(normalizePhone("0895603512180bu"))
        assertNull(normalizePhone("08a1234567890"))
    }

    @Test fun matchDestinations_dedupAndFilters() {
        val a = Rule(1, "BCA", "bca", "", listOf("6281111111111", "6282222222222"), true)
        val b = Rule(2, "OTP", "", "otp", listOf("6281111111111"), true)
        val off = Rule(3, "Off", "bca", "", listOf("6283333333333"), false)
        assertEquals(listOf("6281111111111", "6282222222222"), matchDestinations(listOf(a, b, off), "BCA", "Kode OTP 123"))
        assertEquals(emptyList<String>(), matchDestinations(listOf(a), "XENDIT", "Kode 1"))
    }

    @Test fun classifyStatus_mapping() {
        assertEquals(SendOutcome.SENT, classifyStatus(200))
        assertEquals(SendOutcome.QUEUED, classifyStatus(202))
        assertEquals(SendOutcome.RETRY, classifyStatus(null))
        assertEquals(SendOutcome.RETRY, classifyStatus(400))
        assertEquals(SendOutcome.FAILED, classifyStatus(401))
        assertEquals(SendOutcome.FAILED, classifyStatus(502))
        assertEquals(SendOutcome.FAILED, classifyStatus(504))
    }

    @Test fun formatForward_layout() {
        val zone = ZoneId.of("Asia/Jakarta")
        val at = ZonedDateTime.of(2026, 12, 16, 0, 12, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("SMS dari BCA (00:12):\nOTP 1", formatForward("BCA", "OTP 1", at, zone))
    }
}
