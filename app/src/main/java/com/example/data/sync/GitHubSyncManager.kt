package com.example.data.sync

import android.util.Base64
import com.example.data.model.GitHubSyncConfig
import com.example.data.model.SyncStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class GitHubSyncManager(private val scope: CoroutineScope) {

    private val _status = MutableStateFlow(SyncStatus.UNCONFIGURED)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    private val _lastMessage = MutableStateFlow("Configure GitHub repository in Settings to enable auto-push")
    val lastMessage: StateFlow<String> = _lastMessage.asStateFlow()

    private var debounceJob: Job? = null
    private val pendingFiles = linkedMapOf<String, String>()

    fun refreshConfiguredState(config: GitHubSyncConfig) {
        if (isConfigured(config)) {
            if (_status.value == SyncStatus.UNCONFIGURED) {
                _status.value = SyncStatus.IDLE
                _lastMessage.value = "Connected to ${config.owner}/${config.repo} (${config.branch})"
            }
        } else {
            _status.value = SyncStatus.UNCONFIGURED
            _lastMessage.value = "Configure GitHub PAT & repo in Settings"
        }
    }

    fun isConfigured(config: GitHubSyncConfig): Boolean =
        config.token.isNotBlank() && config.owner.isNotBlank() && config.repo.isNotBlank()

    fun queuePush(repoPath: String, content: String, config: GitHubSyncConfig) {
        if (!config.autoSyncEnabled || !isConfigured(config)) return
        synchronized(pendingFiles) {
            pendingFiles[repoPath] = content
        }
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(3500L)
            flushPending(config)
        }
    }

    suspend fun flushPending(config: GitHubSyncConfig) {
        if (!isConfigured(config)) {
            _status.value = SyncStatus.UNCONFIGURED
            return
        }
        val batch: Map<String, String> = synchronized(pendingFiles) {
            val copy = pendingFiles.toMap()
            pendingFiles.clear()
            copy
        }
        if (batch.isEmpty()) return

        _status.value = SyncStatus.SYNCING
        _lastMessage.value = "Syncing ${batch.size} file(s) to GitHub..."

        var allOk = true
        var lastErr = ""
        for ((path, content) in batch) {
            val res = pushSingleFile(config, path, content)
            if (res.isFailure) {
                allOk = false
                lastErr = res.exceptionOrNull()?.message ?: "Push failed"
            }
        }
        if (allOk) {
            _status.value = SyncStatus.SAVED
            _lastMessage.value = "Synced ${batch.size} file(s) to ${config.branch}"
        } else {
            _status.value = SyncStatus.ERROR
            _lastMessage.value = lastErr
        }
    }

    suspend fun pushNow(config: GitHubSyncConfig, files: Map<String, String>): Result<String> {
        if (!isConfigured(config)) {
            _status.value = SyncStatus.UNCONFIGURED
            return Result.failure(IllegalStateException("GitHub credentials not configured"))
        }
        _status.value = SyncStatus.SYNCING
        _lastMessage.value = "Pushing archive snapshot..."

        var pushed = 0
        for ((path, content) in files) {
            val result = pushSingleFile(config, path, content)
            if (result.isFailure) {
                val msg = result.exceptionOrNull()?.message ?: "Sync failed on $path"
                _status.value = SyncStatus.ERROR
                _lastMessage.value = msg
                return Result.failure(IllegalStateException(msg))
            }
            pushed++
        }
        val successMsg = "Pushed $pushed file(s) to ${config.owner}/${config.repo}"
        _status.value = SyncStatus.SAVED
        _lastMessage.value = successMsg
        return Result.success(successMsg)
    }

    private suspend fun pushSingleFile(
        config: GitHubSyncConfig,
        repoPath: String,
        content: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val apiUrl = "https://api.github.com/repos/${config.owner}/${config.repo}/contents/$repoPath"
            var existingSha: String? = null

            val getConn = (URL("$apiUrl?ref=${config.branch}").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer ${config.token}")
                setRequestProperty("Accept", "application/vnd.github+json")
                connectTimeout = 10000
                readTimeout = 10000
            }
            val getCode = getConn.responseCode
            if (getCode in 200..299) {
                val body = getConn.inputStream.bufferedReader().use { it.readText() }
                existingSha = JSONObject(body).optString("sha", null)
            }
            getConn.disconnect()

            val encoded = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val payload = JSONObject().apply {
                put("message", "chore(life-os): sync $repoPath")
                put("content", encoded)
                put("branch", config.branch.ifBlank { "main" })
                if (!existingSha.isNullOrBlank()) {
                    put("sha", existingSha)
                }
            }

            val putConn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                doOutput = true
                setRequestProperty("Authorization", "Bearer ${config.token}")
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("Content-Type", "application/json")
                connectTimeout = 12000
                readTimeout = 12000
            }
            OutputStreamWriter(putConn.outputStream).use { it.write(payload.toString()) }

            val putCode = putConn.responseCode
            if (putCode !in 200..299) {
                val errBody = putConn.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP $putCode"
                putConn.disconnect()
                throw IllegalStateException("GitHub API $putCode: $errBody")
            }
            putConn.disconnect()
        }
    }
}
