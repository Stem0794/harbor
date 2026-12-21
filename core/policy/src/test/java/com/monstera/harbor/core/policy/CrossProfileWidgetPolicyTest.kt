package com.monstera.harbor.core.policy

import com.monstera.harbor.core.topology.PackageName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossProfileWidgetPolicyTest {
    private val target = PackageName("com.example.target")
    private val unrelated = "com.example.other"

    @Test
    fun widgetIsOffByDefaultAndOnlyAnExplicitEnableChangesSelectedPackage() = runBlocking {
        val platform = FakePlatform(present = setOf(unrelated))
        val policy = CheckedCrossProfileWidgetPolicy(platform)
        assertEquals(PolicyResult.Success(CrossProfileWidgetAccess.Disabled), policy.accessFor(target))
        assertTrue(platform.changes.isEmpty())
        assertEquals(PolicyResult.Success(CrossProfileWidgetAccess.Enabled), policy.setAccess(target, true))
        assertEquals(setOf(unrelated, target.value), platform.allowed)
        assertEquals(listOf("add:${target.value}"), platform.changes)
    }

    @Test
    fun disablingOnlyRevokesSelectedPackageEvenIfItsProviderDisappeared() = runBlocking {
        val platform = FakePlatform(present = setOf(unrelated, target.value), hasWidget = false)
        val policy = CheckedCrossProfileWidgetPolicy(platform)
        assertEquals(PolicyResult.Success(CrossProfileWidgetAccess.Enabled), policy.accessFor(target))
        assertEquals(PolicyResult.Success(CrossProfileWidgetAccess.Disabled), policy.setAccess(target, false))
        assertEquals(PolicyResult.Success(CrossProfileWidgetAccess.NoProvider), policy.accessFor(target))
        assertEquals(setOf(unrelated), platform.allowed)
        assertEquals(listOf("remove:${target.value}"), platform.changes)
    }

    @Test
    fun foreignOrPersonalContextNeverReadsOrWritesPolicy() = runBlocking {
        val platform = FakePlatform(workOwner = false)
        val policy = CheckedCrossProfileWidgetPolicy(platform)
        val read = policy.accessFor(target) as PolicyResult.Failure
        assertFalse(read.recoverable)
        assertTrue(policy.setAccess(target, true) is PolicyResult.Failure)
        assertEquals(0, platform.reads)
        assertTrue(platform.changes.isEmpty())
    }

    @Test
    fun providerAbsentCannotBeEnabled() = runBlocking {
        val platform = FakePlatform(hasWidget = false)
        val policy = CheckedCrossProfileWidgetPolicy(platform)
        assertEquals(PolicyResult.Success(CrossProfileWidgetAccess.NoProvider), policy.accessFor(target))
        assertTrue(policy.setAccess(target, true) is PolicyResult.Failure)
        assertTrue(platform.changes.isEmpty())
    }

    @Test
    fun falseReturnWithUnchangedPermissionIsNotReportedAsSuccess() = runBlocking {
        val platform = FakePlatform(present = setOf(unrelated, target.value), result = false, applies = false)
        val policy = CheckedCrossProfileWidgetPolicy(platform)
        assertTrue(policy.setAccess(target, false) is PolicyResult.Failure)
        assertEquals(setOf(unrelated, target.value), platform.allowed)
        assertEquals(2, platform.reads)
    }

    @Test
    fun evenTrueReturnDoesNotProveThePermissionWasApplied() = runBlocking {
        val platform = FakePlatform(present = setOf(unrelated), applies = false)
        val policy = CheckedCrossProfileWidgetPolicy(platform)
        assertTrue(policy.setAccess(target, true) is PolicyResult.Failure)
        assertEquals(setOf(unrelated), platform.allowed)
        assertEquals(2, platform.reads)
    }

    @Test
    fun noOpDoesNotContactTheMutationEndpoint() = runBlocking {
        val platform = FakePlatform(present = setOf(unrelated, target.value))
        val policy = CheckedCrossProfileWidgetPolicy(platform)
        assertEquals(PolicyResult.Success(CrossProfileWidgetAccess.Enabled), policy.setAccess(target, true))
        assertEquals(PolicyResult.Success(CrossProfileWidgetAccess.Disabled), policy.setAccess(PackageName("com.example.none"), false))
        assertTrue(platform.changes.isEmpty())
    }

    @Test
    fun refusedPlatformChangeDoesNotGrantAccess() = runBlocking {
        val platform = FakePlatform(present = setOf(unrelated), mutationError = SecurityException())
        val policy = CheckedCrossProfileWidgetPolicy(platform)
        val result = policy.setAccess(target, true) as PolicyResult.Failure
        assertFalse(result.recoverable)
        assertEquals(setOf(unrelated), platform.allowed)
    }

    @Test
    fun unreadableStateAfterWriteDoesNotInventSuccessOrTouchUnrelatedEntries() = runBlocking {
        val platform = FakePlatform(present = setOf(unrelated), failSecondRead = true)
        val policy = CheckedCrossProfileWidgetPolicy(platform)
        assertTrue(policy.setAccess(target, true) is PolicyResult.Failure)
        assertEquals(listOf("add:${target.value}"), platform.changes)
        assertEquals(PolicyResult.Success(CrossProfileWidgetAccess.Enabled), policy.accessFor(target))
        assertEquals(setOf(unrelated, target.value), platform.allowed)
    }

    @Test(expected = CancellationException::class)
    fun cancellationIsNotConvertedToAnAndroidFailure() {
        runBlocking {
            CheckedCrossProfileWidgetPolicy(FakePlatform(mutationError = CancellationException())).setAccess(target, true)
        }
    }

    @Test
    fun olderAndroidDoesNotReadOrMutateWidgetPolicies() = runBlocking {
        val platform = FakePlatform(supported = false)
        val policy = CheckedCrossProfileWidgetPolicy(platform)
        val unsupported = PolicyResult.Failure("Requires Android 11 or newer", false)
        assertEquals(unsupported, policy.accessFor(target))
        assertEquals(unsupported, policy.setAccess(target, true))
        assertEquals(0, platform.reads)
        assertTrue(platform.changes.isEmpty())
    }

    private class FakePlatform(
        present: Set<String> = emptySet(),
        private val supported: Boolean = true,
        private val hasWidget: Boolean = true,
        private val workOwner: Boolean = true,
        private val result: Boolean = true,
        private val applies: Boolean = true,
        private val mutationError: RuntimeException? = null,
        private val failSecondRead: Boolean = false,
    ) : WidgetPolicyPlatform {
        val allowed = present.toMutableSet()
        val changes = mutableListOf<String>()
        var reads = 0

        override fun isSupported() = supported

        override fun isCurrentWorkProfileOwner() = workOwner
        override fun providers(): Set<String> {
            reads++
            if (reads == 2 && failSecondRead) error("not readable")
            return allowed.toSet()
        }

        override fun hasInstalledWorkWidget(packageName: String) = hasWidget
        override fun addProvider(packageName: String) = change("add", packageName) { allowed.add(packageName) }
        override fun removeProvider(packageName: String) = change("remove", packageName) { allowed.remove(packageName) }

        private fun change(action: String, packageName: String, update: () -> Unit): Boolean {
            changes += "$action:$packageName"
            mutationError?.let { throw it }
            if (applies) update()
            return result
        }
    }
}
