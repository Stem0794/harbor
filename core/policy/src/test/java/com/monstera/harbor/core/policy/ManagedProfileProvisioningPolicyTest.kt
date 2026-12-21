package com.monstera.harbor.core.policy

import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import java.util.concurrent.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ManagedProfileProvisioningPolicyTest {
    @Test
    fun allowedCapabilityUsesManagedProfileProvisioningActionOnMinSdk29Path() {
        var checkedAction: String? = null
        val policy = AndroidManagedProfileProvisioningPolicy { action ->
            checkedAction = action
            true
        }

        assertEquals(ManagedProfileProvisioningCapability.Allowed, policy.capability())
        assertEquals(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE, checkedAction)
    }

    @Test
    fun blockedCapabilityReportsAndroidManagementState() {
        val policy = AndroidManagedProfileProvisioningPolicy { false }

        assertEquals(
            ManagedProfileProvisioningCapability.Blocked(
                ManagedProfileProvisioningBlockReason.ANDROID_MANAGEMENT_STATE,
            ),
            policy.capability(),
        )
    }

    @Test
    fun failedCapabilityCheckFailsClosed() {
        val policy = AndroidManagedProfileProvisioningPolicy {
            error("Device policy service unavailable")
        }

        assertEquals(
            ManagedProfileProvisioningCapability.Blocked(
                ManagedProfileProvisioningBlockReason.CAPABILITY_CHECK_FAILED,
            ),
            policy.capability(),
        )
    }

    @Test
    fun allowedPreflightLaunchesProvisioning() {
        var launched = false
        val preflight = ManagedProfileProvisioningPreflight(
            policy = FixedProvisioningPolicy(ManagedProfileProvisioningCapability.Allowed),
        )

        val result = preflight.start { launched = true }

        assertTrue(launched)
        assertEquals(ManagedProfileProvisioningStartResult.Started, result)
    }

    @Test
    fun blockedPreflightDoesNotLaunchProvisioning() {
        var launched = false
        val capability = ManagedProfileProvisioningCapability.Blocked(
            ManagedProfileProvisioningBlockReason.ANDROID_MANAGEMENT_STATE,
        )
        val preflight = ManagedProfileProvisioningPreflight(FixedProvisioningPolicy(capability))

        val result = preflight.start { launched = true }

        assertFalse(launched)
        assertEquals(ManagedProfileProvisioningStartResult.Blocked(capability), result)
    }

    @Test
    fun missingSystemHandlerReportsFailureWithoutRetrying() {
        var attempts = 0
        val preflight = ManagedProfileProvisioningPreflight(
            FixedProvisioningPolicy(ManagedProfileProvisioningCapability.Allowed),
        )

        val result = preflight.start {
            attempts++
            throw ActivityNotFoundException()
        }

        assertEquals(
            ManagedProfileProvisioningStartResult.LaunchFailed(
                ManagedProfileProvisioningLaunchFailureReason.NO_SYSTEM_HANDLER,
            ),
            result,
        )
        assertEquals(1, attempts)
        // If Android's state changes later, a new tap can still try normally.
        assertEquals(ManagedProfileProvisioningStartResult.Started, preflight.start { attempts++ })
        assertEquals(2, attempts)
    }

    @Test
    fun deniedLaunchAfterAllowedCheckReportsRejection() {
        val preflight = ManagedProfileProvisioningPreflight(
            FixedProvisioningPolicy(ManagedProfileProvisioningCapability.Allowed),
        )

        assertEquals(
            ManagedProfileProvisioningStartResult.LaunchFailed(
                ManagedProfileProvisioningLaunchFailureReason.ANDROID_REJECTED_LAUNCH,
            ),
            preflight.start { throw SecurityException() },
        )
    }

    @Test
    fun cancellationAndUnrelatedErrorsAreNotConvertedToLaunchFailures() {
        val preflight = ManagedProfileProvisioningPreflight(
            FixedProvisioningPolicy(ManagedProfileProvisioningCapability.Allowed),
        )
        val cancelled = CancellationException("screen left")
        val unrelated = IllegalStateException("unexpected lifecycle error")

        assertSame(cancelled, assertThrows(CancellationException::class.java) {
            preflight.start { throw cancelled }
        })
        assertSame(unrelated, assertThrows(IllegalStateException::class.java) {
            preflight.start { throw unrelated }
        })
    }

    private class FixedProvisioningPolicy(
        private val value: ManagedProfileProvisioningCapability,
    ) : ManagedProfileProvisioningPolicy {
        override fun capability(): ManagedProfileProvisioningCapability = value
    }
}
