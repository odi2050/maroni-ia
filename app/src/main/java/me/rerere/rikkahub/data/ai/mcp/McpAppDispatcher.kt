package me.rerere.rikkahub.data.ai.mcp

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.*

/** A dispatcher belongs to one authenticated view and must be discarded with it. */
internal class McpAppDispatcher(
    private val policy: McpAppPolicy,
    private val confirm: suspend (McpAppRpc.Request) -> Boolean,
    handlers: Map<String, suspend (JsonObject) -> JsonElement>,
) {
    private val handlers = handlers.toMap()
    private val mutex = Mutex()
    private var initialized = false
    private var ready = false
    private var initialSent = false

    suspend fun initialNotifications(input: JsonObject, result: JsonObject): List<JsonObject> = mutex.withLock {
        if (!ready || initialSent) return@withLock emptyList()
        initialSent = true
        listOf("ui/notifications/tool-input" to input, "ui/notifications/tool-result" to result).map { (method, params) ->
            buildJsonObject { put("jsonrpc", "2.0"); put("method", method); put("params", params) }
        }
    }

    suspend fun dispatch(raw: String): JsonObject? = mutex.withLock {
        val request = McpAppRpc.parse(raw) ?: return@withLock null
        val id = request.id
        fun error(code: Int, message: String) = id?.let { McpAppRpc.error(it, code, message) }

        if (request.method == "ui/initialize" && initialized)
            return@withLock error(-32600, "Already initialized")
        if (request.method != "ui/initialize" && !initialized)
            return@withLock error(-32600, "Initialization required")
        if (!ready && request.method !in setOf("ui/initialize", "ui/notifications/initialized"))
            return@withLock error(-32600, "View not ready")

        val handler = handlers[request.method]
            ?: return@withLock error(-32601, "Method unavailable")

        try {
            when (policy.evaluate(request)) {
                McpAppPolicy.Decision.DENY -> return@withLock error(-32001, "Permission denied")
                McpAppPolicy.Decision.REQUIRE_CONFIRMATION ->
                    if (withTimeoutOrNull(45_000L) { confirm(request) } != true)
                        return@withLock error(-32001, "Permission denied or confirmation expired")
                McpAppPolicy.Decision.ALLOW -> Unit
            }
            val result = withTimeoutOrNull(125_000L) { handler(request.params) }
                ?: return@withLock error(-32000, "Host action timed out")
            if (request.method == "ui/initialize") initialized = true
            if (request.method == "ui/notifications/initialized") ready = true
            id?.let {
                buildJsonObject {
                    put("jsonrpc", "2.0")
                    put("id", it)
                    put("result", result)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error(-32603, "Host action failed")
        }
    }
}
