package com.monstera.harbor.core.policy

import android.app.admin.DevicePolicyManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Process
import android.os.UserManager
import com.monstera.harbor.core.topology.PackageName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface CrossProfileWidgetAccess {
    data object Enabled : CrossProfileWidgetAccess
    data object Disabled : CrossProfileWidgetAccess
    data object NoProvider : CrossProfileWidgetAccess
}

interface CrossProfileWidgetPolicy {
    suspend fun accessFor(packageName: PackageName): PolicyResult<CrossProfileWidgetAccess>

    suspend fun setAccess(
        packageName: PackageName,
        enabled: Boolean,
    ): PolicyResult<CrossProfileWidgetAccess>
}

internal interface WidgetPolicyPlatform {
    fun isSupported(): Boolean
    fun isCurrentWorkProfileOwner(): Boolean
    fun providers(): Set<String>
    fun hasInstalledWorkWidget(packageName: String): Boolean
    fun addProvider(packageName: String): Boolean
    fun removeProvider(packageName: String): Boolean
}

internal class CheckedCrossProfileWidgetPolicy(
    private val platform: WidgetPolicyPlatform,
) : CrossProfileWidgetPolicy {
    private val mutex = Mutex()

    override suspend fun accessFor(packageName: PackageName) = inWorkProfile {
        val target = packageName.value
        PolicyResult.Success(
            when {
                target in platform.providers() -> CrossProfileWidgetAccess.Enabled
                platform.hasInstalledWorkWidget(target) -> CrossProfileWidgetAccess.Disabled
                else -> CrossProfileWidgetAccess.NoProvider
            },
        )
    }

    override suspend fun setAccess(packageName: PackageName, enabled: Boolean) = inWorkProfile {
        val target = packageName.value
        val desired = if (enabled) CrossProfileWidgetAccess.Enabled else CrossProfileWidgetAccess.Disabled
        val current = target in platform.providers()
        if (current == enabled) return@inWorkProfile PolicyResult.Success(desired)
        if (enabled && !platform.hasInstalledWorkWidget(target)) {
            return@inWorkProfile PolicyResult.Failure("No widget provider is available for this Work app", false)
        }

        // These platform operations affect one package. Never replace the list to undo a change.
        val changed = if (enabled) platform.addProvider(target) else platform.removeProvider(target)
        val actual = target in platform.providers()
        when {
            actual == enabled -> PolicyResult.Success(desired) // A verified, possibly concurrent no-op.
            !changed -> PolicyResult.Failure("Android did not apply the requested widget policy")
            else -> PolicyResult.Failure("Android did not confirm the requested widget policy; reopen the app actions")
        }
    }

    private suspend fun inWorkProfile(
        action: () -> PolicyResult<CrossProfileWidgetAccess>,
    ): PolicyResult<CrossProfileWidgetAccess> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                when {
                    !platform.isSupported() -> PolicyResult.Failure("Requires Android 11 or newer", false)
                    !platform.isCurrentWorkProfileOwner() -> PolicyResult.Failure("Harbor is not the owner of the current Work profile", false)
                    else -> action()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: SecurityException) {
                PolicyResult.Failure("Android refused this Work profile widget operation", false)
            } catch (_: RuntimeException) {
                PolicyResult.Failure("Could not verify the widget policy; reopen the app actions")
            }
        }
    }
}

class AndroidCrossProfileWidgetPolicy private constructor(
    delegate: CrossProfileWidgetPolicy,
) : CrossProfileWidgetPolicy by delegate {
    constructor(context: Context, admin: ComponentName) : this(
        CheckedCrossProfileWidgetPolicy(AndroidWidgetPolicyPlatform(context, admin)),
    )
}

private class AndroidWidgetPolicyPlatform(
    context: Context,
    private val admin: ComponentName,
) : WidgetPolicyPlatform {
    private val manager = context.getSystemService(DevicePolicyManager::class.java)
    private val users = context.getSystemService(UserManager::class.java)
    private val widgets = AppWidgetManager.getInstance(context)
    private val harborPackage = context.packageName

    override fun isSupported() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    override fun isCurrentWorkProfileOwner() =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            admin.packageName == harborPackage &&
            users?.isManagedProfile == true &&
            manager?.isProfileOwnerApp(harborPackage) == true &&
            manager.isAdminActive(admin)

    override fun providers() = checkNotNull(manager).getCrossProfileWidgetProviders(admin).orEmpty().toSet()

    override fun hasInstalledWorkWidget(packageName: String) =
        widgets?.getInstalledProvidersForPackage(packageName, Process.myUserHandle())
            ?.any { it.provider.packageName == packageName } == true

    override fun addProvider(packageName: String) =
        checkNotNull(manager).addCrossProfileWidgetProvider(admin, packageName)

    override fun removeProvider(packageName: String) =
        checkNotNull(manager).removeCrossProfileWidgetProvider(admin, packageName)
}
