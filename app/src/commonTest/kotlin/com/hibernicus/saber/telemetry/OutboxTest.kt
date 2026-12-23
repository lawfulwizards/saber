package com.hibernicus.saber.telemetry

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OutboxTest {

    private fun outbox(vararg items: OutboxItem) = Outbox { 0L }.also { it.restore(items.toList()) }
    private fun item(kind: OutboxKind, id: String = "a", at: Long = 0L) = OutboxItem(id, kind, "p", "install-1", nextAttemptAt = at)

    @Test fun backoffGrowsAndCaps() {
        assertTrue(Backoff.delayMs(3, 0.0) > Backoff.delayMs(1, 0.0))
        assertEquals(Backoff.CAP_MS, Backoff.delayMs(20, 0.0))
    }

    @Test fun deleteDropsPendingTelemetry() {
        val o = outbox(item(OutboxKind.TELEMETRY))
        o.enqueueDelete("install-1")
        assertEquals(1, o.all().size)
        assertEquals(OutboxKind.DELETE, o.all().single().kind)
    }

    @Test fun deleteNotDuplicated() {
        val o = outbox()
        o.enqueueDelete("install-1"); o.enqueueDelete("install-1")
        assertEquals(1, o.all().size)
    }

    @Test fun newestTelemetryReplacesOldest() {
        val o = outbox()
        o.enqueueTelemetry("one", "install-1"); o.enqueueTelemetry("two", "install-1")
        assertEquals("two", o.all().single().payload)
    }

    @Test fun failureBacksOffThenGivesUp() {
        val o = outbox(item(OutboxKind.TELEMETRY))
        assertFalse(o.markFailed(o.all().single(), 0L))
        assertNull(o.due(1L))
        repeat(Backoff.MAX_ATTEMPTS - 1) { o.markFailed(o.all().single(), 10_000_000L) }
        assertEquals(1, o.failed().size)
    }

    @Test fun duePicksEarliest() {
        val o = outbox(item(OutboxKind.TELEMETRY, "a", 10L), item(OutboxKind.DELETE, "b", 5L))
        assertEquals("b", o.due(20L)?.id)
    }
}
