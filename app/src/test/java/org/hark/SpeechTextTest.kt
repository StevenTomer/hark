package org.hark

import org.hark.domain.IncomingMessage
import org.hark.domain.SpeechText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechTextTest {
    @Test fun formatsSenderAndText() =
        assertEquals("Message from Ann: hi", SpeechText.format(IncomingMessage("Ann", "hi", null, 0)))

    @Test fun groupReadsOnlyTheSender() =
        assertEquals("Message from Bob: dinner?", SpeechText.format(IncomingMessage("Bob", "dinner?", "Ann, Bob, Carol", 0)))

    @Test fun formatsAttachment() =
        assertEquals("Message from Bob sent an attachment.", SpeechText.format(IncomingMessage("Bob", null, null, 0)))

    @Test fun voicemailTitleIsNotPrefixed() =
        assertEquals("New voicemail from Ann: call me", SpeechText.format(IncomingMessage("New voicemail from Ann", "call me", null, 0, true)))

    @Test fun truncatesLongMessagesAtWordBoundary() {
        val out = SpeechText.format(IncomingMessage("Ann", "word ".repeat(300), null, 0))
        assertTrue(out.endsWith("message truncated."))
        assertTrue(out.length < SpeechText.MAX_CHARS + 60)
    }

    @Test fun largeNumbersAreReadDigitByDigit() =
        assertEquals("Message from Ann: code 2 5 9 7 5 1 8 3 2 4 1 ok",
            SpeechText.format(IncomingMessage("Ann", "code 25975183241 ok", null, 0)))

    @Test fun smallNumbersStayNumbers() =
        assertEquals("Message from Ann: 10000 and 9999 on 2026-11-30",
            SpeechText.format(IncomingMessage("Ann", "10000 and 9999 on 2026-11-30", null, 0)))

    @Test fun boundaryAndShortCodeSender() {
        assertEquals("1 0 0 0 1", SpeechText.spellLongNumbers("10001"))
        assertEquals("0 1 2 3 4", SpeechText.spellLongNumbers("01234"))
        assertEquals("Message from 2 2 3 9 5: hi", SpeechText.format(IncomingMessage("22395", "hi", null, 0)))
    }

    @Test fun phoneNumbersAreReadDigitByDigit() {
        val g = "5 5 5, 7 7 7, 8 8 8 8"
        for (n in listOf("(555) 777-8888", "555-777-8888", "555.777.8888", "555 777 8888"))
            assertEquals(n, "call $g now", SpeechText.spellNumbers("call $n now"))
        assertEquals("plus 1, $g", SpeechText.spellNumbers("+1 555 777 8888"))
        assertEquals("plus 1 5 5 5 7 7 7 8 8 8 8", SpeechText.spellNumbers("+15557778888"))
        assertEquals("1, 8 0 0, 5 5 5, 1 2 3 4", SpeechText.spellNumbers("1-800-555-1234"))
        assertEquals("dial 5 5 5, 1 2 3 4.", SpeechText.spellNumbers("dial 555-1234."))
        assertEquals("dial 5 5 5, 1 2 3 4 or 5 5 5, 4 3 2 1", SpeechText.spellNumbers("dial 555 1234 or 555.4321"))
        assertEquals("Message from $g: hi", SpeechText.format(IncomingMessage("(555) 777-8888", "hi", null, 0)))
    }

    @Test fun otherNumbersAreLeftAlone() {
        assertEquals("2026-11-30 at 10:30, \$1,250 for 3 4", SpeechText.spellNumbers("2026-11-30 at 10:30, \$1,250 for 3 4"))
    }
}
