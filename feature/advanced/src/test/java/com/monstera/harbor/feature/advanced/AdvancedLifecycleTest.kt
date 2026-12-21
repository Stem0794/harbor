package com.monstera.harbor.feature.advanced

import com.monstera.harbor.core.topology.PrivilegedBackend
import com.monstera.harbor.core.topology.PrivilegedResult
import java.lang.reflect.Proxy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdvancedLifecycleTest {
    private fun viewModel(): AdvancedViewModel {
        val backend = Proxy.newProxyInstance(
            PrivilegedBackend::class.java.classLoader,
            arrayOf(PrivilegedBackend::class.java),
        ) { _, _, _ -> error("Test must not call a real backend") } as PrivilegedBackend
        return AdvancedViewModel(backend)
    }

    @Test fun leavingPanelClearsBusyWithoutResubmittingAndAllowsNewAction() = runBlocking {
        val model = viewModel()
        val pending = CompletableDeferred<Unit>()
        var starts = 0
        var successes = 0
        val panel = launch(start = CoroutineStart.UNDISPATCHED) {
            model.runVisibleOperation(
                operation = {
                    starts++
                    pending.await()
                    PrivilegedResult.Success(Unit)
                },
                onSuccess = { successes++; "Done" },
            )
        }
        assertTrue(model.state.value.busy)
        panel.cancelAndJoin()
        assertTrue(panel.isCancelled)
        assertFalse(model.state.value.busy)
        assertNull(model.state.value.status)
        assertEquals(1, starts)
        assertEquals(0, successes)

        model.runVisibleOperation({ PrivilegedResult.Success(Unit) }) { "Fresh action" }
        assertEquals("Fresh action", model.state.value.status)
        assertFalse(model.state.value.busy)
    }

    @Test fun staleSuccessAfterCancellationCannotUpdatePanelState() = runBlocking {
        val model = viewModel()
        var delivered = false
        val pending = CompletableDeferred<Unit>()
        val panel = launch(start = CoroutineStart.UNDISPATCHED) {
            model.runVisibleOperation(
                operation = {
                    try {
                        pending.await()
                    } catch (_: CancellationException) {
                        // Model a dependency that translates cancellation into a return value.
                    }
                    PrivilegedResult.Success(Unit)
                },
                onSuccess = { delivered = true; "Incorrect success" },
            )
        }
        assertTrue(model.state.value.busy)
        panel.cancelAndJoin()
        assertFalse(delivered)
        assertNull(model.state.value.status)
        assertFalse(model.state.value.busy)
    }

    @Test fun duplicateClickCannotStartASecondRequestWhileBusy() = runBlocking {
        val model = viewModel()
        val pending = CompletableDeferred<Unit>()
        var starts = 0
        val panel = launch(start = CoroutineStart.UNDISPATCHED) {
            model.runVisibleOperation(
                operation = {
                    starts++
                    pending.await()
                    PrivilegedResult.Success(Unit)
                },
                onSuccess = { "First action done" },
            )
        }
        model.runVisibleOperation(
            operation = { starts++; PrivilegedResult.Success(Unit) },
            onSuccess = { "Second action done" },
        )
        assertEquals(1, starts)
        assertTrue(model.state.value.busy)
        pending.complete(Unit)
        panel.join()
        assertEquals("First action done", model.state.value.status)
        assertFalse(model.state.value.busy)
    }

    @Test fun backendFailuresAndExceptionsReleaseBusyWithoutReportingSuccess() = runBlocking {
        val model = viewModel()
        model.runVisibleOperation<Unit>(
            operation = { PrivilegedResult.Failure("Unavailable") },
            onSuccess = { error("must not report success") },
        )
        assertEquals("Unavailable", model.state.value.status)
        assertFalse(model.state.value.busy)
        model.runVisibleOperation<Unit>(
            operation = { throw IllegalStateException("Backend stopped") },
            onSuccess = { error("must not report success") },
        )
        assertEquals("Backend stopped", model.state.value.status)
        assertFalse(model.state.value.busy)
    }
}
