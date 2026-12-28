package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppParserTest {

    @Test
    fun parsesAndroidAndIphoneTurkishFormatsWithMultilineAndInvisibleChars() {
        val sample = """
            ‎28.12.2026 09:00 - Mesajlar ve aramalar uçtan uca şifrelidir.
            28.12.2026 10:15 - Ahmet Müdür: Yarın 10-18 yazıyorum
            Pazar da olabilir haber ver
            28/12/2026, 10:45 - Mehmet: <Medya dahil edilmedi>
            [28.12.2026 11:00:10] Ahmet Müdür: Salı iptal oldu
            [28.12.2026 11:30:00] Mehmet: Tamam abi gelirim
            [28.12.2026 11:31:00] Mehmet: Bu mesaj silindi
        """.trimIndent()

        val parsed = WhatsAppParser.parseText(sample, "test.txt")

        assertEquals(2, parsed.senders.size)
        assertEquals(5, parsed.messages.size)
        assertEquals(1, parsed.skippedSystemLines)
        assertEquals(1, parsed.mediaCount)
        assertEquals(1, parsed.deletedCount)
        assertTrue(parsed.messages[0].text.contains("Pazar da olabilir haber ver"))

        val formatted = WhatsAppParser.formatForGemini(parsed.messages, "Mehmet", "Ahmet Müdür")
        assertTrue(formatted.contains("[2026-12-28 Pzt 10:15] [ISVEREN] Ahmet Müdür:"))
        assertTrue(formatted.contains("[2026-12-28 Pzt 11:30] [BEN] Mehmet:"))

        val stats = WhatsAppParser.computeStats(parsed.messages, "Mehmet", "Ahmet Müdür")
        assertEquals(5, stats.totalMessages)
        assertEquals(30.0, stats.avgReplyMinutesMe, 0.5)
        assertEquals(15.0, stats.avgReplyMinutesEmployer, 0.5)
    }

    @Test
    fun dateHelperComputesTurkishWeekdayCorrectly() {
        val ymd = DateHelper.parseIso("2026-12-28")!!
        assertEquals("Pzt", ymd.weekdayShort())
        assertEquals("Pazartesi", ymd.weekdayFull())
        assertEquals("28 Ara 2026", ymd.toDisplayTr())
    }
}
