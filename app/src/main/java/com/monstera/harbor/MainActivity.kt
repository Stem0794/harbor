package com.monstera.harbor

import android.app.admin.DevicePolicyManager
import android.content.ClipData
import android.content.ComponentName
import android.content.Intent
import android.content.pm.CrossProfileApps
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import androidx.core.net.toUri
import com.monstera.harbor.ui.HarborRoot
import com.monstera.harbor.ui.theme.HarborTheme
import com.monstera.harbor.core.policy.ManagedProfileProvisioningPreflight
import com.monstera.harbor.core.policy.ManagedProfileProvisioningStartResult
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val provisioningLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { recreate() }
    private val filesToWorkPicker = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris -> sendFilesToWork(uris) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val graph = (application as HarborApplication).graph
        setContent {
            HarborTheme {
                DeviceOwnerRecovery()
                HarborRoot(
                    graph = graph,
                    onProvision = { beginProvisioning(graph) },
                    onOpenWorkHarbor = ::openWorkHarbor,
                    onOpenSystemSettings = ::openSystemSettings,
                    onLaunchPackage = ::launchPackage,
                    onOpenPackageDetails = ::openPackageDetails,
                    onUninstallPackage = ::uninstallPackage,
                    onAddShortcut = ::addShortcut,
                    onOpenPersonalHarbor = ::openPersonalHarbor,
                    onSendFilesToWork = ::pickFilesToSend,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (application as HarborApplication).graph.privilegedBackend.refresh()
    }

    private fun beginProvisioning(graph: HarborGraph): ManagedProfileProvisioningStartResult =
        ManagedProfileProvisioningPreflight(graph.provisioningPolicy).start {
            val intent = Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE)
                .putExtra(DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME, graph.admin)
            provisioningLauncher.launch(intent)
        }

    private fun openWorkHarbor(): Boolean {
        // CrossProfileApps exposes the profiles that this app can reach, rather than
        // every full Android user. This avoids accidentally opening Harbor in a
        // secondary user when the work-profile button is pressed.
        val crossProfileApps = getSystemService(CrossProfileApps::class.java)
        val target = runCatching { crossProfileApps.targetUserProfiles.singleOrNull() }
            .getOrNull()
            ?: return false
        return runCatching {
            crossProfileApps.startMainActivity(ComponentName(this, MainActivity::class.java), target)
            true
        }.getOrDefault(false)
    }

    private fun openSystemSettings() {
        startActivity(Intent(Settings.ACTION_SETTINGS))
    }

    private fun openPersonalHarbor(): Boolean {
        val crossProfileApps = getSystemService(CrossProfileApps::class.java)
        val target = crossProfileApps.targetUserProfiles.singleOrNull() ?: return false
        return runCatching {
            crossProfileApps.startMainActivity(
                ComponentName(this, MainActivity::class.java),
                target,
            )
            true
        }.getOrDefault(false)
    }

    private fun pickFilesToSend() {
        filesToWorkPicker.launch(arrayOf("*/*"))
    }

    private fun sendFilesToWork(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val selected = uris.take(MAX_SHARED_FILES)
        val shareIntent = Intent(
            if (selected.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE,
        ).apply {
            setPackage(packageName)
            type = selected.mapNotNull(contentResolver::getType).distinct().singleOrNull() ?: "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newUri(contentResolver, "Harbor file", selected.first()).apply {
                selected.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
            if (selected.size == 1) {
                putExtra(Intent.EXTRA_STREAM, selected.first())
            } else {
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(selected))
            }
        }
        runCatching {
            startActivity(Intent.createChooser(shareIntent, "Send to Harbor work profile"))
        }.onFailure {
            Toast.makeText(
                this@MainActivity,
                "Work Harbor is not available as a Share target. Open work Harbor, enable Share, then retry.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    private fun launchPackage(packageName: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
        return runCatching { startActivity(intent); true }.getOrDefault(false)
    }

    private fun openPackageDetails(packageName: String) {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData("package:$packageName".toUri()),
        )
    }

    private fun uninstallPackage(packageName: String) {
        startActivity(Intent(Intent.ACTION_DELETE, "package:$packageName".toUri()))
    }

    private suspend fun addShortcut(packageName: String): Boolean {
        val graph = (application as HarborApplication).graph
        val targetPackage = com.monstera.harbor.core.topology.PackageName(packageName)
        suspend fun unavailable(appLabel: String = packageName): Boolean {
            graph.preferences.saveShortcutRequestNotice(targetPackage, appLabel, false)
            return false
        }
        val shortcutManager = getSystemService(ShortcutManager::class.java)
        if (!shortcutManager.isRequestPinShortcutSupported) return unavailable()
        val applicationInfo = runCatching { packageManager.getApplicationInfo(packageName, 0) }.getOrNull()
            ?: return unavailable()
        val appLabel = applicationInfo.loadLabel(packageManager).toString().ifBlank { packageName }
        val signerDigests = PackageSigner.fingerprints(packageManager, packageName)
        if (signerDigests.isEmpty()) return unavailable(appLabel)
        val shortcutId = launcherShortcutId(packageName)
        graph.preferences.saveShortcut(
            shortcutId,
            targetPackage,
            signerDigests,
        )
        val drawable = applicationInfo.loadIcon(packageManager)
        val iconSize = maxOf(drawable.intrinsicWidth, drawable.intrinsicHeight, 1)
        val bitmap = Bitmap.createBitmap(iconSize, iconSize, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).also { canvas ->
            drawable.setBounds(0, 0, iconSize, iconSize)
            drawable.draw(canvas)
        }
        val shortcut = ShortcutInfo.Builder(this, shortcutId)
            .setActivity(ComponentName(this, MainActivity::class.java))
            .setShortLabel(appLabel)
            .setLongLabel("Launch $appLabel")
            .setIcon(Icon.createWithBitmap(bitmap))
            .setIntent(
                Intent(this, ShortcutEntryActivity::class.java)
                    .setAction(Intent.ACTION_VIEW)
                    .putExtra(Intent.EXTRA_SHORTCUT_ID, shortcutId),
            )
            .build()
        val requestAccepted = runCatching { shortcutManager.requestPinShortcut(shortcut, null) }.getOrDefault(false)
        withContext(NonCancellable) {
            if (!requestAccepted) graph.preferences.removeShortcut(shortcutId)
            graph.preferences.saveShortcutRequestNotice(targetPackage, appLabel, requestAccepted)
        }
        if (requestAccepted) {
            Toast.makeText(
                this,
                "Pin request sent; your launcher controls the confirmation",
                Toast.LENGTH_LONG,
            ).show()
        }
        return requestAccepted
    }

    private companion object {
        const val MAX_SHARED_FILES = 50
    }
}

internal fun launcherShortcutId(packageName: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(packageName.toByteArray(StandardCharsets.UTF_8))
    val buffer = ByteBuffer.wrap(digest)
    return UUID(buffer.long, buffer.long).toString()
}

private enum class RecoveryStep { CHECK, OFFER, CONFIRM, RELEASING, RELEASED, FAILED, HIDDEN }

@Composable
private fun MainActivity.DeviceOwnerRecovery() {
    var step by remember { mutableStateOf(RecoveryStep.CHECK) }
    val policy = remember { getSystemService(DevicePolicyManager::class.java) }
    LaunchedEffect(step) {
        when (step) {
            RecoveryStep.CHECK -> {
                val owner = runCatching { policy.isDeviceOwnerApp(packageName) }.getOrDefault(false)
                step = if (owner) RecoveryStep.OFFER else RecoveryStep.HIDDEN
            }
            RecoveryStep.RELEASING -> {
                val released = withContext(Dispatchers.IO) {
                    try {
                        if (policy.isDeviceOwnerApp(packageName)) {
                            @Suppress("DEPRECATION")
                            policy.clearDeviceOwnerApp(packageName)
                        }
                        !policy.isDeviceOwnerApp(packageName)
                    } catch (_: RuntimeException) {
                        false
                    }
                }
                step = if (released) RecoveryStep.RELEASED else RecoveryStep.FAILED
            }
            else -> Unit
        }
    }

    val message = when (step) {
        RecoveryStep.OFFER -> "Harbor manages this entire device. If you set this up by mistake, you can release Device Owner privileges."
        RecoveryStep.CONFIRM -> "Harbor will lose control of this device. Some restrictions and managed data may remain. This does not create a work profile or request a factory reset. Continue only on your own device."
        RecoveryStep.RELEASING -> "Waiting for Android to release ownership…"
        RecoveryStep.RELEASED -> "Android confirms Harbor is no longer Device Owner. You can now try uninstalling Harbor in Settings."
        RecoveryStep.FAILED -> "Harbor could not verify removal. Reopen Harbor and check the device administrator status in Android Settings."
        else -> return
    }
    val busy = step == RecoveryStep.RELEASING
    AlertDialog(
        onDismissRequest = { if (!busy) step = RecoveryStep.HIDDEN },
        title = { Text("Device Owner recovery") },
        text = { Text(message) },
        dismissButton = {
            if (step == RecoveryStep.OFFER || step == RecoveryStep.CONFIRM) {
                TextButton(onClick = { step = RecoveryStep.HIDDEN }) { Text("Cancel") }
            }
        },
        confirmButton = {
            when (step) {
                RecoveryStep.OFFER -> TextButton(onClick = { step = RecoveryStep.CONFIRM }) {
                    Text("Review removal")
                }
                RecoveryStep.CONFIRM -> TextButton(onClick = { step = RecoveryStep.RELEASING }) {
                    Text("Release ownership")
                }
                RecoveryStep.RELEASED -> TextButton(onClick = { recreate() }) { Text("Done") }
                RecoveryStep.FAILED -> TextButton(onClick = { step = RecoveryStep.HIDDEN }) { Text("Close") }
                else -> Unit
            }
        },
    )
}
