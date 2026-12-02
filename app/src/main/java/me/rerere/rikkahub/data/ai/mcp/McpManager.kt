package me.rerere.rikkahub.data.ai.mcp

import android.content.Context
import androidx.core.net.toUri
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.sse.SSE
import io.ktor.serialization.kotlinx.json.json
import io.modelcontextprotocol.kotlin.sdk.client.Client
import io.modelcontextprotocol.kotlin.sdk.types.ImageContent
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import me.rerere.ai.ui.UIMessagePart
import me.rerere.oauth.CustomTabsOAuthAuthorizationLauncher
import me.rerere.oauth.OAuthHttpClient
import me.rerere.oauth.OAuthLoopbackCallbackServer
import me.rerere.rikkahub.AppScope
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.files.FilesManager
import me.rerere.rikkahub.data.files.saveUploadFromBytes
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.utils.JsonInstant
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import kotlin.io.encoding.Base64
import kotlin.uuid.Uuid

/**
 * MCP 子系统的公共入口。
 *
 * 这里仅协调配置、OAuth、连接注册表与 UI 内容转换；单个服务器的连接状态机由
 * [McpSessionRegistry] 管理，OAuth 协议细节由 [McpOAuthCoordinator] 管理。
 */
class McpManager(
    private val settingsStore: SettingsStore,
    private val appScope: AppScope,
    private val filesManager: FilesManager,
) {
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.MINUTES)
        .writeTimeout(120, TimeUnit.SECONDS)
        .followSslRedirects(false)
        .followRedirects(true)
        .build()

    private val httpClient = HttpClient(OkHttp) {
        engine {
            preconfigured = okHttpClient
        }
        install(ContentNegotiation) {
            json(Json {
                prettyPrint = true
                isLenient = true
            })
        }
        install(SSE)
    }

    private val appResults = McpAppResultCache()

    internal fun getAppResult(token: String, serverId: Uuid, toolName: String, invocationId: String, messageId: String): JsonObject? =
        appResults.get(token, serverId, toolName, "$messageId:$invocationId")

    private val statusStore = McpStatusStore()
    private val oauthCallbackServer = OAuthLoopbackCallbackServer(
        port = MCP_OAUTH_CALLBACK_PORT,
        callbackPath = MCP_OAUTH_CALLBACK_PATH,
    )
    private val oauthCoordinator = McpOAuthCoordinator(
        settingsStore = settingsStore,
        appScope = appScope,
        oauthClient = OAuthHttpClient(okHttpClient),
        discoveryClient = McpOAuthDiscoveryClient(okHttpClient),
        callbackServer = oauthCallbackServer,
        authorizationLauncher = CustomTabsOAuthAuthorizationLauncher,
        updateStatus = statusStore::update,
    )
    private val sessionRegistry = McpSessionRegistry(
        settingsStore = settingsStore,
        appScope = appScope,
        httpClient = httpClient,
        oauthCoordinator = oauthCoordinator,
        statusStore = statusStore,
    )

    init {
        appScope.launch {
            settingsStore.settingsFlow
                .map { settings -> settings.mcpServers }
                .distinctUntilChanged()
                .collect(sessionRegistry::reconcile)
        }
    }

    val syncingStatus: StateFlow<Map<Uuid, McpStatus>>
        get() = statusStore.status

    fun getClient(config: McpServerConfig): Client? = sessionRegistry.getClient(config.id)

    fun getStatus(config: McpServerConfig): Flow<McpStatus> = sessionRegistry.getStatus(config.id)

    fun getAllAvailableTools(assistant: Assistant): List<Triple<Uuid, String, McpTool>> {
        val settings = settingsStore.settingsFlow.value
        return settings.mcpServers
            .filter { it.commonOptions.enable && it.id in assistant.mcpServers }
            .flatMap { server ->
                server.commonOptions.tools
                    .filter { tool -> tool.enable }
                    .map { tool -> Triple(server.id, server.commonOptions.name, tool) }
            }
    }

    suspend fun callTool(serverId: Uuid, toolName: String, args: JsonObject): List<UIMessagePart> {
        val allowed = settingsStore.settingsFlow.value.mcpServers.any { server ->
            server.id == serverId && server.commonOptions.enable &&
                server.commonOptions.tools.any { it.name == toolName && it.enable && it.modelVisible }
        }
        if (!allowed) return listOf(UIMessagePart.Text("MCP tool is not permitted for model execution"))
        val result = try {
            sessionRegistry.callTool(serverId, toolName, args)
        } catch (e: CancellationException) {
            throw e
        } catch (e: McpClientUnavailableException) {
            return listOf(UIMessagePart.Text("Failed to execute MCP tool: ${e.message ?: e.javaClass.name}"))
        }
        // Structured content is part of the model-facing MCP result; never include private _meta.
        val nativeResult = Json.encodeToJsonElement(result) as? JsonObject
        val structured = nativeResult?.get("structuredContent")
        val parts = result.content.map { content ->
            when (content) {
                is TextContent -> UIMessagePart.Text(content.text)
                is ImageContent -> convertImageContentToFilePart(content)
                else -> UIMessagePart.Text(JsonInstant.encodeToString(content))
            }
        }
        val output = if (structured != null && structured !is kotlinx.serialization.json.JsonNull) {
            parts + UIMessagePart.Text(structured.toString())
        } else parts
        val invocation = kotlin.coroutines.coroutineContext[me.rerere.ai.core.ToolInvocationContext]?.let { context ->
            if (context.messageId.isBlank()) null else "${context.messageId}:${context.invocationId}"
        }
        val appAllowed = settingsStore.settingsFlow.value.mcpServers.any { server ->
            server.id == serverId && server.commonOptions.enable && server.commonOptions.tools.any {
                it.name == toolName && it.enable && it.appVisible
            }
        }
        val token = if (appAllowed && invocation != null && nativeResult != null)
            appResults.put(serverId, toolName, invocation, nativeResult) else null
        if (token == null) return output
        val marker = UIMessagePart.Text("", JsonObject(mapOf("maroniAppResult" to kotlinx.serialization.json.JsonPrimitive(token))))
        return output + marker
    }

    internal suspend fun readAppResource(serverId: Uuid, toolName: String): McpAppResource? =
        sessionRegistry.readAppResource(serverId, toolName)

    /** UI calls are scoped to the originating assistant, server and tool.
     * The caller must obtain explicit user confirmation before invoking this method.
     */
    internal suspend fun callAppTool(
        assistant: Assistant,
        serverId: Uuid,
        originatingTool: String,
        toolName: String,
        args: JsonObject,
    ): kotlinx.serialization.json.JsonElement {
        require(serverId in assistant.mcpServers)
        val allowed = getAllAvailableTools(assistant).any {
            it.first == serverId && it.third.name == toolName && it.third.appVisible
        }
        require(allowed)
        requireNotNull(sessionRegistry.readAppResource(serverId, originatingTool))
        require(getAllAvailableTools(assistant).any {
            it.first == serverId && it.third.name == toolName && it.third.appVisible
        })
        return Json.encodeToJsonElement(
            io.modelcontextprotocol.kotlin.sdk.types.CallToolResult.serializer(),
            sessionRegistry.callTool(serverId, toolName, args),
        )
    }

    suspend fun addClient(config: McpServerConfig) = sessionRegistry.addClient(config)

    suspend fun removeClient(config: McpServerConfig) = sessionRegistry.removeClient(config)

    suspend fun syncAll() = sessionRegistry.syncAll()

    fun startAuthorization(config: McpServerConfig, context: Context) {
        oauthCoordinator.startAuthorization(config, context)
    }

    fun cancelAuthorization(config: McpServerConfig) {
        oauthCoordinator.cancelAuthorization(config.id)
    }

    suspend fun clearAuthorization(config: McpServerConfig) {
        val freshConfig = oauthCoordinator.clearAuthorization(config)
        sessionRegistry.addClient(freshConfig)
    }

    private suspend fun convertImageContentToFilePart(image: ImageContent): UIMessagePart.Image {
        val bytes = Base64.decode(image.data)
        val extension = android.webkit.MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(image.mimeType) ?: "bin"
        val entity = filesManager.saveUploadFromBytes(
            bytes = bytes,
            displayName = "mcp_image.$extension",
            mimeType = image.mimeType,
        )
        return UIMessagePart.Image(url = filesManager.getFile(entity).toUri().toString())
    }
}
