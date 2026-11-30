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
        assertEquals("Message from Ann: 10000 and 9999 and 555-1234",
            SpeechText.format(IncomingMessage("Ann", "10000 and 9999 and 555-1234", null, 0)))

    @Test fun boundaryAndShortCodeSender() {
        assertEquals("1 0 0 0 1", SpeechText.spellLongNumbers("10001"))
        assertEquals("0 1 2 3 4", SpeechText.spellLongNumbers("01234"))
        assertEquals("Message from 2 2 3 9 5: hi", SpeechText.format(IncomingMessage("22395", "hi", null, 0)))
    }
}
