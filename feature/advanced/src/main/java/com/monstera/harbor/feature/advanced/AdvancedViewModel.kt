package com.monstera.harbor.feature.advanced

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.monstera.harbor.core.topology.PrivilegedBackend
import com.monstera.harbor.core.topology.PrivilegedResult
import com.monstera.harbor.core.topology.SystemDiagnostics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

data class AdvancedUiState(
    val diagnostics: SystemDiagnostics? = null,
    val status: String? = null,
    val busy: Boolean = false,
)

class AdvancedViewModel(private val backend: PrivilegedBackend) : ViewModel() {
    private val _state = MutableStateFlow(AdvancedUiState())
    val state = _state.asStateFlow()

    private val operationLock = Mutex()

    internal fun setStatus(value: String?) { _state.update { it.copy(status = value) } }

    fun refreshDiagnostics() {
        viewModelScope.launch {
            runVisibleOperation(backend::diagnostics) { diagnostics ->
                _state.update { it.copy(diagnostics = diagnostics) }
                "Diagnostics refreshed"
            }
        }
    }

    fun runOperation(operation: suspend () -> PrivilegedResult<*>) {
        viewModelScope.launch {
            runVisibleOperation(operation) { "Operation completed" }
        }
    }

    // Run in the caller's scope: leaving a panel cancels its request rather than
    // relaunching it in the Activity. The Activity's busy flag must still clear.
    internal suspend fun <T> runVisibleOperation(
        operation: suspend () -> PrivilegedResult<T>,
        onSuccess: (T) -> String,
    ) {
        currentCoroutineContext().ensureActive()
        if (!operationLock.tryLock()) return
        try {
            _state.update { it.copy(busy = true, status = null) }
            val result = operation()
            currentCoroutineContext().ensureActive()
            setStatus(when (result) {
                is PrivilegedResult.Success -> onSuccess(result.value)
                is PrivilegedResult.Failure -> result.reason
            })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            setStatus(error.message ?: error.javaClass.simpleName)
        } finally {
            _state.update { it.copy(busy = false) }
            operationLock.unlock()
        }
    }

    class Factory(private val backend: PrivilegedBackend) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(AdvancedViewModel::class.java))
            return AdvancedViewModel(backend) as T
        }
    }
}
