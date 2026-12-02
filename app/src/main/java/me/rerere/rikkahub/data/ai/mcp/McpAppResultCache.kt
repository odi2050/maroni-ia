package me.rerere.rikkahub.data.ai.mcp

import android.os.SystemClock
import kotlinx.serialization.json.JsonObject
import kotlin.uuid.Uuid

/** Private in-memory payloads; only opaque random handles enter message metadata. */
internal class McpAppResultCache(private val clock: () -> Long = SystemClock::elapsedRealtime) {
    private data class Entry(val server: Uuid, val tool: String, val invocation: String,
        val result: JsonObject, val bytes: Int, val created: Long)
    private val entries = LinkedHashMap<String, Entry>()
    private var total = 0

    @Synchronized
    fun put(server: Uuid, tool: String, invocation: String, result: JsonObject): String? {
        val bytes = result.toString().toByteArray(Charsets.UTF_8).size
        if (bytes > 2 * 1024 * 1024 || invocation.isBlank()) return null
        prune()
        while (entries.size >= 16 || total + bytes > 8 * 1024 * 1024) {
            remove(entries.keys.first())
        }
        val token = Uuid.random().toString()
        entries[token] = Entry(server, tool, invocation, result, bytes, clock())
        total += bytes
        return token
    }

    @Synchronized
    fun get(token: String, server: Uuid, tool: String, invocation: String): JsonObject? {
        prune()
        return entries[token]?.takeIf {
            it.server == server && it.tool == tool && it.invocation == invocation
        }?.result
    }

    private fun prune() {
        val now = clock()
        entries.filterValues { now - it.created > 15 * 60 * 1000L }.keys.toList().forEach(::remove)
    }

    private fun remove(token: String) {
        entries.remove(token)?.let { total -= it.bytes }
    }
}
