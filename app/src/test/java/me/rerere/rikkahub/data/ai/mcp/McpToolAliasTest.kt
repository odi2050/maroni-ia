package me.rerere.rikkahub.data.ai.mcp

import kotlin.uuid.Uuid
import org.junit.Assert.*
import org.junit.Test

class McpToolAliasTest {
    @Test fun aliasesAreStableAndBounded() {
        val server = Uuid.random()
        val name = "outil réseau / " + "x".repeat(300)
        val alias = McpToolAlias.encode(server, name)
        assertEquals(63, alias.length)
        assertTrue(alias.matches(Regex("[a-zA-Z0-9_-]+")))
        assertEquals(alias, McpToolAlias.encode(server, name))
        assertNotEquals(alias, McpToolAlias.encode(server, name + "2"))
        assertNotEquals(alias, McpToolAlias.encode(Uuid.random(), name))
    }
}
