package me.rerere.rikkahub.data.ai.mcp

import java.security.MessageDigest
import kotlin.uuid.Uuid

internal object McpToolAlias {
    fun encode(serverId: Uuid, toolName: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(toolName.toByteArray(Charsets.UTF_8))
            .take(12).joinToString("") { "%02x".format(it.toInt() and 255) }
        return "mcp__${serverId.toString().replace("-", "")}__${digest}"
    }
}
