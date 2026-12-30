package app.beta

import org.junit.Assert.*
import org.junit.Test

class AppUpdaterTest {
    @Test
    fun parsesReleaseMarkerAndDetectsNewerVersion() {
        val sampleJson =
            """
            {
              "tag_name": "latest-debug",
              "body": "<!-- versionCode:112 versionName:0.4-dev.12 -->\nอัปเดตใหม่\nติดตั้งทับได้",
              "assets": [
                {
                  "name": "Beta-Secretary-latest-debug.apk",
                  "size": 95000000,
                  "browser_download_url": "https://example.com/debug.apk"
                },
                {
                  "name": "Beta-Secretary-latest-release.apk",
                  "size": 81000000,
                  "browser_download_url": "https://example.com/release.apk"
                }
              ]
            }
            """.trimIndent()

        val newer = parseReleaseUpdateInfo(sampleJson, currentVersionCode = 103)!!
        assertTrue(newer.hasUpdate)
        assertEquals(112, newer.versionCode)
        assertEquals("0.4-dev.12", newer.versionName)
        assertEquals("Beta-Secretary-latest-release.apk", newer.apkName)
        assertEquals("https://example.com/release.apk", newer.downloadUrl)
        assertFalse(newer.notes.contains("<!--"))

        val same = parseReleaseUpdateInfo(sampleJson, currentVersionCode = 112)!!
        assertFalse(same.hasUpdate)

        val older = parseReleaseUpdateInfo(sampleJson, currentVersionCode = 120)!!
        assertFalse(older.hasUpdate)
    }
}
