package com.liaquatali.netcheck.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liaquatali.netcheck.core.CheckResult
import com.liaquatali.netcheck.core.ReachabilityChecker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

data class CheckUiState(
    val input: String = "",
    val results: List<CheckResult> = emptyList(),
    val running: Boolean = false,
    val completed: Int = 0,
    val total: Int = 0,
    val filter: String = "ALL"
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

class NetCheckViewModel : ViewModel() {
    private val checker = ReachabilityChecker()
    private val _state = MutableStateFlow(CheckUiState())
    val state = _state.asStateFlow()

    fun setInput(value: String) { _state.update { it.copy(input = value) } }
    fun clearInput() { _state.update { it.copy(input = "", results = emptyList(), completed = 0, total = 0) } }
    fun setFilter(value: String) { _state.update { it.copy(filter = value) } }

    private var checkJob: kotlinx.coroutines.Job? = null

    fun start() {
        val targets = _state.value.input.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (targets.isEmpty() || _state.value.running) return
        checkJob?.cancel()
        _state.update { it.copy(results = emptyList(), running = true, completed = 0, total = targets.size) }
        checkJob = viewModelScope.launch {
            val semaphore = Semaphore(15)
            try {
                coroutineScope {
                    targets.map { target ->
                        async(Dispatchers.IO) {
                            semaphore.withPermit {
                                kotlinx.coroutines.ensureActive()
                                val result = checker.check(target)
                                _state.update { current -> current.copy(results = current.results + result, completed = current.completed + 1) }
                            }
                        }
                    }.awaitAll()
                }
            } catch (_: CancellationException) {
                // Stop requested; completed results remain visible.
            } finally {
                _state.update { it.copy(running = false) }
                checkJob = null
            }
        }
    }

    fun stop() {
        checkJob?.cancel()
        checkJob = null
        _state.update { it.copy(running = false) }
    }
}
