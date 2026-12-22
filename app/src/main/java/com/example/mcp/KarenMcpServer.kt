package com.example.mcp

import com.example.agent.AutonomousTaskExecutor
import com.example.linux.LinuxAutomataRuntime
import com.example.model.AutonomousActionType
import com.example.model.McpCallLog
import com.example.model.McpToolDefinition
import com.example.model.ModulePackId
import com.example.model.PlannedAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class KarenMcpServer(
    private val taskExecutor: AutonomousTaskExecutor,
    private val linuxRuntime: LinuxAutomataRuntime,
    private val isModuleInstalled: (ModulePackId) -> Boolean,
    private val requestModuleDownload: suspend (ModulePackId) -> Boolean,
    private val shouldAutoDownload: () -> Boolean,
) {
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val _callLogs = MutableStateFlow<List<McpCallLog>>(emptyList())
    val callLogs: StateFlow<List<McpCallLog>> = _callLogs.asStateFlow()

    val toolCatalog: List<McpToolDefinition> = listOf(
        McpToolDefinition(
            name = "hands.diagnostics",
            description = "Scan real Android battery, storage, and network telemetry via Android Hands",
            requiredModule = ModulePackId.ANDROID_HANDS,
            sampleArgsJson = """{}""",
        ),
        McpToolDefinition(
            name = "hands.flashlight",
            description = "Toggle or set hardware camera flash LED via Android Hands",
            requiredModule = ModulePackId.ANDROID_HANDS,
            sampleArgsJson = """{"state":"toggle"}""",
        ),
        McpToolDefinition(
            name = "hands.timer",
            description = "Start a countdown timer via Android Clock Intent",
            requiredModule = ModulePackId.ANDROID_HANDS,
            sampleArgsJson = """{"seconds":"60","label":"Karen MCP Timer"}""",
        ),
        McpToolDefinition(
            name = "hands.volume",
            description = "Set or mute Android media audio volume",
            requiredModule = ModulePackId.ANDROID_HANDS,
            sampleArgsJson = """{"percent":"40"}""",
        ),
        McpToolDefinition(
            name = "hands.web_search",
            description = "Launch a web search query via Android Hands",
            requiredModule = ModulePackId.ANDROID_HANDS,
            sampleArgsJson = """{"query":"Model Context Protocol"}""",
        ),
        McpToolDefinition(
            name = "linux.exec",
            description = "Execute a sandboxed POSIX shell command in Karen Linux",
            requiredModule = ModulePackId.LINUX_RUNTIME,
            sampleArgsJson = """{"command":"uname -a"}""",
        ),
        McpToolDefinition(
            name = "linux.bg_job",
            description = "Queue an autonomous background daemon script in Karen Linux",
            requiredModule = ModulePackId.LINUX_RUNTIME,
            sampleArgsJson = """{"name":"Audit","command":"sh /home/karen/sys_audit.sh"}""",
        ),
    )

    suspend fun handleJsonRpc(rawRequestJson: String): String {
        val timestamp = timeFormat.format(Date())
        return try {
            if (!isModuleInstalled(ModulePackId.MCP_BRIDGE)) {
                if (shouldAutoDownload()) {
                    requestModuleDownload(ModulePackId.MCP_BRIDGE)
                } else {
                    val err = rpcError("null", -32001, "MCP Server module is not installed. Enable it in Settings.")
                    recordLog(rawRequestJson, err, false, timestamp)
                    return err
                }
            }

            val req = JSONObject(rawRequestJson)
            val id = req.opt("id")?.toString() ?: "1"
            val method = req.optString("method")
            val params = req.optJSONObject("params") ?: JSONObject()

            val response = when (method) {
                "initialize" -> {
                    val result = JSONObject()
                        .put("protocolVersion", "2024-11-05")
                        .put("serverInfo", JSONObject().put("name", "karen-automata-mcp").put("version", "4.2.0"))
                        .put("capabilities", JSONObject().put("tools", JSONObject()).put("resources", JSONObject()))
                    rpcResult(id, result)
                }

                "tools/list" -> {
                    val arr = JSONArray()
                    toolCatalog.forEach { def ->
                        arr.put(
                            JSONObject()
                                .put("name", def.name)
                                .put("description", def.description)
                                .put("moduleInstalled", isModuleInstalled(def.requiredModule)),
                        )
                    }
                    rpcResult(id, JSONObject().put("tools", arr))
                }

                "resources/list" -> {
                    val arr = JSONArray()
                        .put(JSONObject().put("uri", "karen://device/telemetry").put("name", "Device Telemetry"))
                        .put(JSONObject().put("uri", "karen://linux/status").put("name", "Linux Daemon Status"))
                    rpcResult(id, JSONObject().put("resources", arr))
                }

                "tools/call" -> {
                    val toolName = params.optString("name")
                    val args = params.optJSONObject("arguments") ?: JSONObject()
                    executeToolCall(id, toolName, args)
                }

                else -> rpcError(id, -32601, "Method not found: $method")
            }

            val ok = !response.contains("\"error\"")
            recordLog(rawRequestJson, response, ok, timestamp)
            response
        } catch (e: Exception) {
            val err = rpcError("null", -32700, "JSON-RPC Parse/Exec Error: ${e.localizedMessage ?: "invalid"}")
            recordLog(rawRequestJson, err, false, timestamp)
            err
        }
    }

    suspend fun callTool(toolName: String, argsJson: String): String {
        val argsObj = runCatching { JSONObject(argsJson) }.getOrElse { JSONObject() }
        val request = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", UUID.randomUUID().toString().take(8))
            .put("method", "tools/call")
            .put(
                "params",
                JSONObject()
                    .put("name", toolName)
                    .put("arguments", argsObj),
            )
        return handleJsonRpc(request.toString(2))
    }

    private suspend fun executeToolCall(id: String, toolName: String, args: JSONObject): String {
        val def = toolCatalog.firstOrNull { it.name == toolName }
            ?: return rpcError(id, -32602, "Unknown MCP tool: $toolName")

        if (!isModuleInstalled(def.requiredModule)) {
            if (shouldAutoDownload()) {
                val installed = requestModuleDownload(def.requiredModule)
                if (!installed) {
                    return rpcError(id, -32002, "Failed to install required module ${def.requiredModule.title}")
                }
            } else {
                return rpcError(
                    id,
                    -32002,
                    "Required module '${def.requiredModule.title}' is not downloaded. Request it in Settings.",
                )
            }
        }

        val textOutput = when (toolName) {
            "hands.diagnostics" -> {
                val res = taskExecutor.execute(
                    PlannedAction(UUID.randomUUID().toString(), AutonomousActionType.SYSTEM_DIAGNOSTICS, "MCP Diagnostics"),
                )
                res.step.detail
            }
            "hands.flashlight" -> {
                val state = args.optString("state", "toggle").lowercase()
                val actionType = when (state) {
                    "on" -> AutonomousActionType.TORCH_ON
                    "off" -> AutonomousActionType.TORCH_OFF
                    else -> AutonomousActionType.TORCH_TOGGLE
                }
                taskExecutor.execute(PlannedAction(UUID.randomUUID().toString(), actionType, "MCP Flashlight")).step.detail
            }
            "hands.timer" -> {
                val sec = args.optString("seconds", "60")
                val label = args.optString("label", "Karen MCP Timer")
                taskExecutor.execute(
                    PlannedAction(
                        UUID.randomUUID().toString(),
                        AutonomousActionType.SET_TIMER,
                        "MCP Timer",
                        mapOf("seconds" to sec, "label" to label),
                    ),
                ).step.detail
            }
            "hands.volume" -> {
                val pct = args.optString("percent", "40")
                taskExecutor.execute(
                    PlannedAction(
                        UUID.randomUUID().toString(),
                        AutonomousActionType.VOLUME_SET,
                        "MCP Volume",
                        mapOf("percent" to pct),
                    ),
                ).step.detail
            }
            "hands.web_search" -> {
                val q = args.optString("query", "Karen OS")
                taskExecutor.execute(
                    PlannedAction(
                        UUID.randomUUID().toString(),
                        AutonomousActionType.WEB_SEARCH,
                        "MCP Search",
                        mapOf("query" to q),
                    ),
                ).step.detail
            }
            "linux.exec" -> {
                val cmd = args.optString("command", "uname -a")
                linuxRuntime.runCommand(cmd)
            }
            "linux.bg_job" -> {
                val name = args.optString("name", "MCP Background Job")
                val cmd = args.optString("command", "sh /home/karen/sys_audit.sh")
                val job = linuxRuntime.enqueueBackgroundJob(name, cmd)
                "Queued background job ${job.id.take(8)}: $cmd"
            }
            else -> "Unsupported tool"
        }

        val contentArr = JSONArray().put(
            JSONObject().put("type", "text").put("text", textOutput),
        )
        return rpcResult(id, JSONObject().put("content", contentArr))
    }

    private fun rpcResult(id: String, result: JSONObject): String =
        JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", id)
            .put("result", result)
            .toString(2)

    private fun rpcError(id: String, code: Int, message: String): String =
        JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", id)
            .put("error", JSONObject().put("code", code).put("message", message))
            .toString(2)

    private fun recordLog(req: String, res: String, ok: Boolean, ts: String) {
        _callLogs.update {
            (listOf(McpCallLog(UUID.randomUUID().toString(), req, res, ok, ts)) + it).take(30)
        }
    }
}
