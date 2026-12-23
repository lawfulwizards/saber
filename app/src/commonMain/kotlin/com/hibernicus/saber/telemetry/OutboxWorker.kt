package com.hibernicus.saber.telemetry

import kotlinx.coroutines.delay

class OutboxWorker(
    private val outbox: Outbox,
    private val transport: Transport,
    private val clock: () -> Long,
    private val persist: suspend () -> Unit = {}
) {
    suspend fun drainOnce(): Boolean {
        val item = outbox.due(clock()) ?: return false
        outbox.markInFlight(item)
        val ok = when (item.kind) {
            OutboxKind.TELEMETRY -> transport.post(item.payload)
            OutboxKind.DELETE -> transport.delete(item.installId)
        }
        if (ok) outbox.markDone(item) else outbox.markFailed(item, clock())
        persist()
        return true
    }

    suspend fun runUntilIdle() {
        while (drainOnce()) delay(50)
    }
}
