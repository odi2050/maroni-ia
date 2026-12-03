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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import me.rerere.ai.core.ToolInvocationContext
import kotlin.coroutines.coroutineContext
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

    private val directHttpClient = okHttpClient.newBuilder().followRedirects(false).build()
    private val httpClient = HttpClient(OkHttp) {
        followRedirects = false
        engine {
            preconfigured = directHttpClient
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

    internal fun getAppResult(token: String, owner: McpAppResultOwner): JsonObject? {
        val client = sessionRegistry.currentAppClient(owner.serverId) ?: return null
        return appResults.get(token, owner, client)
    }

    private val statusStore = McpStatusStore()
    private val oauthCallbackServer = OAuthLoopbackCallbackServer(
        port = MCP_OAUTH_CALLBACK_PORT,
        callbackPath = MCP_OAUTH_CALLBACK_PATH,
    )
    private val oauthCoordinator = McpOAuthCoordinator(
        settingsStore = settingsStore,
        appScope = appScope,
        oauthClient = OAuthHttpClient(directHttpClient),
        discoveryClient = McpOAuthDiscoveryClient(directHttpClient),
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

    internal suspend fun callTool(
        serverId: Uuid,
        toolName: String,
        args: JsonObject,
        conversationId: Uuid,
        assistantId: Uuid,
    ): List<UIMessagePart> {
        val allowed = settingsStore.settingsFlow.value.mcpServers.any { server ->
            server.id == serverId && server.commonOptions.enable &&
                server.commonOptions.tools.any { it.name == toolName && it.enable && it.modelVisible }
        }
        if (!allowed) return listOf(UIMessagePart.Text("MCP tool is not permitted for model execution"))
        val (result, appClient) = try {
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
        val invocation = coroutineContext[ToolInvocationContext]
        val messageId = invocation?.messageId?.let { Uuid.parseOrNull(it) }
        val resourceUri = settingsStore.settingsFlow.value.mcpServers
            .singleOrNull { it.id == serverId && it.commonOptions.enable }
            ?.commonOptions?.tools?.singleOrNull { it.name == toolName && it.enable && it.appVisible }
            ?.appResourceUri ?: return output
        if (messageId == null || invocation == null) return output
        val token = if (nativeResult != null && appClient === sessionRegistry.currentAppClient(serverId)) {
            val owner = McpAppResultOwner(
                conversationId, assistantId, messageId, invocation.invocationId, serverId, toolName, resourceUri,
            )
            appResults.put(owner, appClient, nativeResult)
        } else null
        val marker = UIMessagePart.Text("", buildJsonObject {
            put("maroniAppResult", JsonPrimitive(token.orEmpty()))
        })
        return output + marker
    }

    internal suspend fun readAppResource(token: String, owner: McpAppResultOwner): McpAppResource? {
        val client = sessionRegistry.currentAppClient(owner.serverId) ?: return null
        appResults.get(token, owner, client) ?: return null
        val resource = sessionRegistry.readAppResource(owner.serverId, owner.toolName, client) ?: return null
        return resource.takeIf {
            it.uri == owner.resourceUri && client === sessionRegistry.currentAppClient(owner.serverId)
        }
    }

    /** The caller obtains explicit user confirmation before invoking this method. */
    internal suspend fun callAppTool(
        token: String,
        owner: McpAppResultOwner,
        assistant: Assistant,
        toolName: String,
        args: JsonObject,
    ): JsonObject {
        require(assistant.id == owner.assistantId && owner.serverId in assistant.mcpServers)
        val client = checkNotNull(sessionRegistry.currentAppClient(owner.serverId))
        checkNotNull(appResults.get(token, owner, client))
        val tools = getAllAvailableTools(assistant)
        require(tools.any { it.first == owner.serverId && it.third.name == owner.toolName &&
            it.third.appVisible && it.third.appResourceUri == owner.resourceUri })
        require(tools.any { it.first == owner.serverId && it.third.name == toolName && it.third.appVisible })
        val result = sessionRegistry.callTool(owner.serverId, toolName, args, expectedAppClient = client)
        return Json.encodeToJsonElement(result.first) as JsonObject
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
