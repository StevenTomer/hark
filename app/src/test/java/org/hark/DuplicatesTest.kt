package org.hark

import org.hark.domain.CrossAppDeduper
import org.hark.domain.IncomingMessage
import org.hark.domain.SenderFilter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossAppDeduperTest {
    private val t = 1_000_000L
    private fun m(sender: String, text: String?) = IncomingMessage(sender, text, null, t)

    @Test fun sameTextThroughOtherAppIsDuplicate() {
        val d = CrossAppDeduper()
        assertFalse(d.isDuplicate("messages", m("Ann", "Dinner at 7?"), t))
        // Voice may show the number instead of the contact name, and spacing/case can differ.
        assertTrue(d.isDuplicate("voice", m("(555) 123-4567", "dinner  at 7?"), t + 20_000))
    }

    @Test fun sameTextInSameAppIsNotDuplicate() {
        val d = CrossAppDeduper()
        assertFalse(d.isDuplicate("messages", m("Ann", "ok"), t))
        assertFalse(d.isDuplicate("messages", m("Bob", "ok"), t + 1_000))
    }

    @Test fun outsideWindowIsNotDuplicate() {
        val d = CrossAppDeduper()
        assertFalse(d.isDuplicate("messages", m("Ann", "hi"), t))
        assertFalse(d.isDuplicate("voice", m("Ann", "hi"), t + 4 * 60_000))
    }

    @Test fun linksCompareAsAttachedLink() {
        val d = CrossAppDeduper()
        assertFalse(d.isDuplicate("messages", m("Ann", "look https://example.com/a"), t))
        assertTrue(d.isDuplicate("voice", m("Ann", "look example.com/a"), t + 1_000))
    }

    @Test fun attachmentsCompareBySender() {
        val d = CrossAppDeduper()
        assertFalse(d.isDuplicate("messages", m("Ann", null), t))
        assertTrue(d.isDuplicate("voice", m("ann", null), t + 1_000))
        assertFalse(d.isDuplicate("voice", m("Bob", null), t + 2_000))
    }
}

class SenderFilterTest {
    private val entries = SenderFilter.parse("+1 (555) 123-4567, 555.987.6543\nSteven Tomer; ")

    @Test fun parsesEntries() = org.junit.Assert.assertEquals(3, entries.size)

    @Test fun numbersMatchInAnyFormat() {
        assertTrue(SenderFilter.isIgnored("555-123-4567", entries))
        assertTrue(SenderFilter.isIgnored("+15559876543", entries))
        assertFalse(SenderFilter.isIgnored("555-123-0000", entries))
    }

    @Test fun namesMatchIgnoringCase() {
        assertTrue(SenderFilter.isIgnored("steven tomer", entries))
        assertFalse(SenderFilter.isIgnored("Steven", entries))
        assertFalse(SenderFilter.isIgnored("Ann", entries))
    }
}
