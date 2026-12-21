package com.monstera.harbor.core.policy

import com.monstera.harbor.core.topology.PackageName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchPolicyOperationsTest {
    private val packages = listOf(
        PackageName("com.example.one"),
        PackageName("com.example.two"),
        PackageName("com.example.three"),
    )

    @Test
    fun preservesPartialFailuresAndOrder() = runBlocking {
        val controller = object : WorkProfileController {
            override fun observeState() = kotlinx.coroutines.flow.emptyFlow<WorkProfileState>()
            override suspend fun setApplicationHidden(packageName: PackageName, hidden: Boolean): PolicyResult<Unit> =
                if (packageName == packages[1]) PolicyResult.Failure("package disappeared") else PolicyResult.Success(Unit)
            override suspend fun isApplicationHidden(packageName: PackageName) = PolicyResult.Success(false)
            override suspend fun allowApkInstalls() = PolicyResult.Success(Unit)
            override suspend fun allowPersonalFileSharing() = PolicyResult.Success(Unit)
        }

        val results = controller.setApplicationHiddenSequentially(packages, hidden = true)

        assertEquals(packages, results.map { it.packageName })
        assertTrue(results[0].success)
        assertFalse(results[1].success)
        assertEquals("package disappeared", results[1].reason)
        assertTrue(results[2].success)
    }
    @Test
    fun cancellationStopsBeforeTheNextApp() = runBlocking {
        val attempted = mutableListOf<PackageName>()
        val cancellation = CancellationException("Batch cancelled")
        val controller = controllerWith { packageName ->
            attempted += packageName
            if (packageName == packages[1]) throw cancellation
            PolicyResult.Success(Unit)
        }

        val failure = runCatching {
            controller.setApplicationHiddenSequentially(packages, hidden = true)
        }.exceptionOrNull()

        assertSame(cancellation, failure)
        assertEquals(packages.take(2), attempted)
    }

    @Test
    fun continuesAfterAnOrdinaryPackageException() = runBlocking {
        val controller = controllerWith { packageName ->
            if (packageName == packages[1]) throw IllegalStateException("app unavailable")
            PolicyResult.Success(Unit)
        }

        val results = controller.setApplicationHiddenSequentially(packages, hidden = false)

        assertEquals(packages, results.map { it.packageName })
        assertEquals(listOf(true, false, true), results.map { it.success })
        assertEquals("app unavailable", results[1].reason)
    }

    private fun controllerWith(change: suspend (PackageName) -> PolicyResult<Unit>): WorkProfileController =
        object : WorkProfileController {
            override fun observeState() = kotlinx.coroutines.flow.emptyFlow<WorkProfileState>()
            override suspend fun setApplicationHidden(packageName: PackageName, hidden: Boolean): PolicyResult<Unit> =
                change(packageName)
            override suspend fun isApplicationHidden(packageName: PackageName) = PolicyResult.Success(false)
            override suspend fun allowApkInstalls() = PolicyResult.Success(Unit)
            override suspend fun allowPersonalFileSharing() = PolicyResult.Success(Unit)
        }
}
