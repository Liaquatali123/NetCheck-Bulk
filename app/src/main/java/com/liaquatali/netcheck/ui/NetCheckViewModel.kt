package com.liaquatali.netcheck.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liaquatali.netcheck.core.CheckResult
import com.liaquatali.netcheck.core.ReachabilityChecker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import org.json.JSONObject

data class CheckUiState(
    val input: String = "", val results: List<CheckResult> = emptyList(),
    val history: List<CheckResult> = emptyList(), val running: Boolean = false,
    val completed: Int = 0, val total: Int = 0, val filter: String = "ALL",
    val error: String? = null
) {
    val reachable get() = results.count { it.reachable }
    val failed get() = results.count { !it.reachable }
    val progress get() = if (total == 0) 0f else completed.toFloat() / total
    val visibleResults get() = when (filter) {
        "UP" -> results.filter { it.reachable }
        "DOWN" -> results.filter { !it.reachable }
        else -> results
    }
}

class NetCheckViewModel(application: Application) : AndroidViewModel(application) {
    private val checker = ReachabilityChecker()
    private val prefs = application.getSharedPreferences("netcheck", 0)
    private val _state = MutableStateFlow(CheckUiState(
        input = prefs.getString("input", "").orEmpty(), history = readHistory()
    ))
    val state = _state.asStateFlow()
    private var checkJob: Job? = null

    fun setInput(value: String) {
        _state.update { it.copy(input = value, error = null) }
        prefs.edit().putString("input", value).apply()
    }
    fun clearInput() {
        setInput("")
        _state.update { it.copy(results = emptyList(), completed = 0, total = 0, error = null) }
    }
    fun setFilter(value: String) { _state.update { it.copy(filter = value) } }

    fun start() {
        val targets = _state.value.input.lineSequence().map(String::trim)
            .filter(String::isNotEmpty).distinct()
            .filterNot { it.contains('/') && !it.startsWith("http://") && !it.startsWith("https://") }
        if (_state.value.running) return
        if (targets.isEmpty()) {
            _state.update { it.copy(error = "Enter at least one host or URL. CIDR and subnet ranges are not supported.") }
            return
        }
        if (targets.size > 500) {
            _state.update { it.copy(error = "Maximum 500 explicit targets per batch.") }
            return
        }
        checkJob?.cancel()
        _state.update { it.copy(results = emptyList(), running = true, completed = 0, total = targets.size, error = null) }
        checkJob = viewModelScope.launch {
            val semaphore = Semaphore(15)
            try {
                coroutineScope {
                    targets.mapIndexed { index, target ->
                        async(Dispatchers.IO) {
                            semaphore.withPermit {
                                val result = checker.check(target)
                                _state.update { current ->
                                    current.copy(results = (current.results + result).sortedBy { targets.indexOf(it.target) },
                                        completed = current.completed + 1)
                                }
                            }
                        }
                    }.awaitAll()
                }
                saveHistory(_state.value.results)
            } catch (_: CancellationException) {
                saveHistory(_state.value.results)
            } finally {
                _state.update { it.copy(running = false) }
                checkJob = null
            }
        }
    }

    fun stop() { checkJob?.cancel(); _state.update { it.copy(running = false) } }

    fun loadTargets(text: String) {
        val cleaned = text.lineSequence().map(String::trim)
            .filter { it.isNotEmpty() && !it.startsWith("#") }.distinct().joinToString("\n")
        setInput(if (_state.value.input.isBlank()) cleaned else _state.value.input.trimEnd() + "\n" + cleaned)
    }

    fun exportText(): String = buildString {
        appendLine("NETCHECK BULK REPORT")
        appendLine("Generated: " + java.time.Instant.now())
        appendLine("Targets: " + _state.value.results.size)
        appendLine()
        _state.value.results.forEach { r ->
            appendLine("[" + (if (r.reachable) "REACHABLE" else "FAILED") + "] " + r.target)
            appendLine("  " + r.summary)
            appendLine("  DNS=" + (r.dnsMs ?: "-") + "ms TCP=" + (r.tcpMs ?: "-") +
                "ms TLS=" + (r.tlsMs ?: "-") + "ms HTTP=" + (r.httpCode ?: "-") + " TOTAL=" + r.totalMs + "ms")
        }
    }

    fun copyTargets(onlyReachable: Boolean = false) =
        _state.value.results.filter { !onlyReachable || it.reachable }.joinToString("\n") { it.target }

    fun clearHistory() {
        prefs.edit().remove("history").apply()
        _state.update { it.copy(history = emptyList()) }
    }

    private fun saveHistory(batch: List<CheckResult>) {
        if (batch.isEmpty()) return
        val merged = (batch + readHistory()).distinctBy { it.target }.take(300)
        val json = JSONArray()
        merged.forEach { r -> json.put(JSONObject().apply {
            put("target", r.target); put("reachable", r.reachable); put("summary", r.summary)
            put("dns", r.dnsMs ?: JSONObject.NULL); put("tcp", r.tcpMs ?: JSONObject.NULL)
            put("tls", r.tlsMs ?: JSONObject.NULL); put("http", r.httpCode ?: JSONObject.NULL)
            put("total", r.totalMs)
        }) }
        prefs.edit().putString("history", json.toString()).apply()
        _state.update { it.copy(history = merged) }
    }

    private fun readHistory(): List<CheckResult> = runCatching {
        val json = JSONArray(prefs.getString("history", "[]"))
        (0 until json.length()).map { i ->
            val o = json.getJSONObject(i)
            fun longOrNull(key: String) = if (o.isNull(key)) null else o.getLong(key)
            CheckResult(o.getString("target"), o.getBoolean("reachable"), o.getString("summary"),
                longOrNull("dns"), longOrNull("tcp"), longOrNull("tls"),
                if (o.isNull("http")) null else o.getInt("http"), o.optLong("total"))
        }
    }.getOrDefault(emptyList())
}
