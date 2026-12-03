package me.rerere.rikkahub.data.ai.mcp

import android.os.SystemClock
import kotlinx.serialization.json.JsonObject
import kotlin.uuid.Uuid

internal data class McpAppResultOwner(
    val conversationId: Uuid,
    val assistantId: Uuid,
    val messageId: Uuid,
    val invocationId: String,
    val serverId: Uuid,
    val toolName: String,
    val resourceUri: String,
)

/** Private in-memory payloads; only opaque random handles enter message metadata. */
internal class McpAppResultCache(private val clock: () -> Long = SystemClock::elapsedRealtime) {
    private data class Entry(
        val owner: McpAppResultOwner,
        val connection: Any,
        val result: JsonObject,
        val bytes: Int,
        val created: Long,
    )
    private val entries = LinkedHashMap<String, Entry>()
    private var total = 0

    @Synchronized
    fun put(owner: McpAppResultOwner, connection: Any, result: JsonObject): String? {
        val bytes = result.toString().toByteArray(Charsets.UTF_8).size
        if (bytes > 2 * 1024 * 1024 || owner.invocationId.isBlank()) return null
        prune()
        while (entries.size >= 16 || total + bytes > 8 * 1024 * 1024) {
            remove(entries.keys.first())
        }
        val token = Uuid.random().toString()
        entries[token] = Entry(owner, connection, result, bytes, clock())
        total += bytes
        return token
    }

    @Synchronized
    fun get(token: String, owner: McpAppResultOwner, connection: Any): JsonObject? {
        prune()
        return entries[token]?.takeIf {
            it.owner == owner && it.connection === connection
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
