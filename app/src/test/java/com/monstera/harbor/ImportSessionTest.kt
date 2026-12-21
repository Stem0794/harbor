package com.monstera.harbor

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportSessionTest {
    @Test(timeout = 5_000)
    fun repeatedStartsKeepOneCopyAndOneAutomaticInstallerHandoff() = runBlocking {
        val copyStarted = CompletableDeferred<Unit>()
        val finishCopy = CompletableDeferred<Outcome>()
        val expected = Outcome(installer = "apk")
        val session = ImportSession(this, Outcome(), Outcome::installer)
        var copies = 0

        session.start {
            copies += 1
            copyStarted.complete(Unit)
            finishCopy.await()
        }
        copyStarted.await()
        session.start { error("The active import must not be started again") }
        assertNull(session.takeInstaller(automatic = true))

        finishCopy.complete(expected)
        session.state.first { it == expected }
        assertEquals("apk", session.takeInstaller(automatic = true))
        session.start { error("The completed import must not be started again") }
        assertNull(session.takeInstaller(automatic = true))
        assertNull(session.takeInstaller(automatic = false))
        assertTrue(session.finishInstaller())
        assertFalse(session.finishInstaller())
        assertEquals("apk", session.takeInstaller(automatic = false))
        assertNull(session.takeInstaller(automatic = false))
        assertEquals(1, copies)
    }

    @Test(timeout = 5_000)
    fun manualHandoffSuppressesAutomaticHandoffButCanBeRetried() = runBlocking {
        val expected = Outcome(installer = "apk")
        val session = ImportSession(this, Outcome(), Outcome::installer)
        session.start { expected }
        session.state.first { it == expected }

        assertEquals("apk", session.takeInstaller(automatic = false))
        assertNull(session.takeInstaller(automatic = true))
        assertNull(session.takeInstaller(automatic = false))
        assertTrue(session.finishInstaller())
        assertNull(session.takeInstaller(automatic = true))
        assertEquals("apk", session.takeInstaller(automatic = false))
    }

    private data class Outcome(val installer: String? = null)
}
