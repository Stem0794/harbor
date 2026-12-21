package com.monstera.harbor

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Scoped to one Activity ViewModel. Start, state updates and handoffs run on its owner thread. */
internal class ImportSession<Result, Installer : Any>(
    private val scope: CoroutineScope,
    initialState: Result,
    private val installerFor: (Result) -> Installer?,
) {
    private val mutableState = MutableStateFlow(initialState)
    val state = mutableState.asStateFlow()
    private var started = false
    private var installerAttempted = false

    fun start(copyFiles: suspend () -> Result) {
        if (started) return
        started = true
        scope.launch { mutableState.value = copyFiles() }
    }

    fun takeInstaller(automatic: Boolean): Installer? {
        val installer = installerFor(state.value) ?: return null
        if (automatic && installerAttempted) return null
        installerAttempted = true
        return installer
    }

    fun updateState(update: (Result) -> Result) {
        mutableState.value = update(state.value)
    }
}
