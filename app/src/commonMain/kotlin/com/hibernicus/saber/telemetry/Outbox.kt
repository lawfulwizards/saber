package com.hibernicus.saber.telemetry

import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

enum class OutboxKind { TELEMETRY, DELETE }
enum class ItemState { PENDING, IN_FLIGHT, DONE, FAILED }

data class OutboxItem(
    val id: String,
    val kind: OutboxKind,
    val payload: String,
    val installId: String,
    val attempts: Int = 0,
    val nextAttemptAt: Long = 0L,
    val state: ItemState = ItemState.PENDING
)

interface Transport {
    suspend fun post(payload: String): Boolean
    suspend fun delete(installId: String): Boolean
}

object Backoff {
    const val BASE_MS = 2_000L
    const val CAP_MS = 300_000L
    const val MAX_ATTEMPTS = 5

    fun delayMs(attempt: Int, jitter: Double = Random.nextDouble(-0.2, 0.2)): Long {
        val raw = BASE_MS * 2.0.pow(attempt.toDouble()) * (1.0 + jitter)
        return min(raw.toLong(), CAP_MS).coerceAtLeast(BASE_MS / 2)
    }
}

class Outbox(private val clock: () -> Long = { 0L }) {

    private val items = mutableListOf<OutboxItem>()

    fun restore(loaded: List<OutboxItem>) {
        items.clear()
        items += loaded.map { it.copy(state = ItemState.PENDING) }
    }

    fun all(): List<OutboxItem> = items.toList()
    fun failed(): List<OutboxItem> = items.filter { it.state == ItemState.FAILED }

    fun enqueueTelemetry(payload: String, installId: String) {
        items.removeAll { it.kind == OutboxKind.TELEMETRY && it.state == ItemState.PENDING }
        items += OutboxItem(newId(), OutboxKind.TELEMETRY, payload, installId, nextAttemptAt = clock())
    }

    fun enqueueDelete(installId: String) {
        items.removeAll { it.kind == OutboxKind.TELEMETRY && it.state != ItemState.DONE }
        if (items.none { it.kind == OutboxKind.DELETE && it.installId == installId }) {
            items += OutboxItem(newId(), OutboxKind.DELETE, "", installId, nextAttemptAt = clock())
        }
    }

    fun due(now: Long): OutboxItem? =
        items.filter { it.state == ItemState.PENDING && it.nextAttemptAt <= now }.minByOrNull { it.nextAttemptAt }

    fun markInFlight(item: OutboxItem) = replace(item, item.copy(state = ItemState.IN_FLIGHT))
    fun markDone(item: OutboxItem) { items.removeAll { it.id == item.id } }

    fun markFailed(item: OutboxItem, now: Long): Boolean {
        val next = item.attempts + 1
        return if (next >= Backoff.MAX_ATTEMPTS) {
            replace(item, item.copy(attempts = next, state = ItemState.FAILED)); true
        } else {
            replace(item, item.copy(attempts = next, state = ItemState.PENDING, nextAttemptAt = now + Backoff.delayMs(next))); false
        }
    }

    private fun replace(item: OutboxItem, with: OutboxItem) {
        val i = items.indexOfFirst { it.id == item.id }
        if (i >= 0) items[i] = with
    }

    private fun newId() = "ob-${clock()}-${Random.nextInt(100_000, 999_999)}"
}
