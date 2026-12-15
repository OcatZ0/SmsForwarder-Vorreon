package net.filltech.smsforwarder.send

import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateClientTest {
    @Test fun parseRelease_picksApkAsset() {
        val json = """{"tag_name":"v1.1.0","html_url":"https://github.com/r/releases/v1.1.0","assets":[
            {"name":"checksums.txt","browser_download_url":"https://x/checksums.txt"},
            {"name":"sms-forwarder-1.1.0.apk","browser_download_url":"https://x/app.apk"}]}"""
        assertEquals(Release("v1.1.0", "https://x/app.apk"), parseRelease(json))
    }

    @Test fun parseRelease_withoutApk_fallsBackToReleasePage() {
        val json = """{"tag_name":"v1.1.0","html_url":"https://github.com/r/releases/v1.1.0","assets":[]}"""
        assertEquals(Release("v1.1.0", "https://github.com/r/releases/v1.1.0"), parseRelease(json))
    }
}
