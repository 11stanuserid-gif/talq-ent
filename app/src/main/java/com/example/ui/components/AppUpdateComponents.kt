package com.example.ui.components

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.remote.BackendAppVersion
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.PillShape

data class InstalledAppVersion(
    val code: Long,
    val name: String
)

@Composable
fun rememberInstalledAppVersion(): InstalledAppVersion {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            InstalledAppVersion(
                code = code,
                name = info.versionName.orEmpty().ifBlank { "1.0" }
            )
        }.getOrDefault(InstalledAppVersion(code = 1L, name = "1.0"))
    }
}

fun isUpdateAvailable(installed: InstalledAppVersion, remote: BackendAppVersion?): Boolean {
    if (remote == null) return false
    if (remote.url.isBlank()) return false
    return remote.code.toLong() > installed.code
}

/**
 * Starts the app update safely without requesting install or storage permissions:
 * - Only allows `https://` (or `http://` fallback check) download URLs.
 * - Uses system `DownloadManager` for direct `.apk` links (writes to Downloads with notification progress),
 *   falling back cleanly to browser `ACTION_VIEW`.
 */
fun launchAppUpdate(context: Context, remote: BackendAppVersion) {
    val cleanUrl = remote.url.trim()
    val uri = runCatching { Uri.parse(cleanUrl) }.getOrNull()
    val scheme = uri?.scheme?.lowercase().orEmpty()
    if (uri == null || (scheme != "https" && scheme != "http")) {
        Toast.makeText(context, "Update link unavailable right now.", Toast.LENGTH_SHORT).show()
        return
    }
    val versionTag = remote.name.ifBlank { remote.code.toString() }
    val isDirectApk = cleanUrl.substringBefore('?').lowercase().endsWith(".apk")
    if (isDirectApk && scheme == "https") {
        val enqueued = runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val req = DownloadManager.Request(uri)
                .setTitle("Talqent v$versionTag update")
                .setDescription("Downloading latest Talqent release")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setMimeType("application/vnd.android.package-archive")
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    "Talqent-$versionTag.apk"
                )
            dm.enqueue(req)
        }.isSuccess
        if (enqueued) {
            Toast.makeText(
                context,
                "Downloading Talqent v$versionTag… Check notifications to install.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
    }
    val opened = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.isSuccess
    if (!opened) {
        Toast.makeText(context, "Could not open update link.", Toast.LENGTH_SHORT).show()
    }
}

/** Compact frosted-glass update banner displayed at the top of the Chats screen when a newer release is live. */
@Composable
fun AppUpdateBanner(
    remote: BackendAppVersion,
    onOpenDetails: () -> Unit,
    onUpdateClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalTalqentGlass.current
    val versionLabel = remote.name.ifBlank { "build ${remote.code}" }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = g.brand.copy(alpha = if (g.isDark) 0.18f else 0.10f),
        border = BorderStroke(1.dp, g.brand.copy(alpha = 0.34f)),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails)
            .testTag("chats_update_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(g.brand.copy(alpha = if (g.isDark) 0.30f else 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = "App update available",
                    tint = g.brand,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Update available · v$versionLabel",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = remote.notes.ifBlank { "Tap to download the latest Talqent release." },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            Button(
                onClick = onUpdateClick,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = g.brand,
                    contentColor = g.onBrand
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("chats_update_now_btn")
            ) {
                Text("Update", style = MaterialTheme.typography.labelLarge)
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("chats_update_dismiss_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss update banner",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/** Modal glass sheet displaying current vs latest version, release notes, and direct update action. */
@Composable
fun AppUpdateDialog(
    installed: InstalledAppVersion,
    remote: BackendAppVersion?,
    checking: Boolean,
    onCheckAgain: () -> Unit,
    onUpdateNow: (BackendAppVersion) -> Unit,
    onDismiss: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val hasUpdate = isUpdateAvailable(installed, remote)
    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(
            cornerRadius = 24.dp,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_update_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(g.brand.copy(alpha = if (g.isDark) 0.25f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (hasUpdate) Icons.Rounded.SystemUpdate else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = g.brand,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                checking -> "Checking for updates…"
                                hasUpdate -> "New update ready"
                                remote != null -> "You're up to date"
                                else -> "App updates"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Installed: v${installed.name} (${installed.code})",
                            style = MonoLabelStyle.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("update_dialog_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                if (checking) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = g.brand
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Checking chat.coinivo.bond…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (remote != null) {
                    Text(
                        text = "Latest release: v${remote.name.ifBlank { "—" }} (build ${remote.code})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = if (hasUpdate) g.brand else MaterialTheme.colorScheme.onSurface
                    )
                    if (remote.notes.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = remote.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (remote.sha256.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "SHA-256: ${remote.sha256.take(18)}…",
                            style = MonoLabelStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                } else {
                    Text(
                        text = "Could not reach the update server right now. Check your connection and try again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(16.dp))

                if (hasUpdate && remote != null) {
                    Button(
                        onClick = {
                            onUpdateNow(remote)
                            onDismiss()
                        },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = g.brand,
                            contentColor = g.onBrand
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("update_dialog_install_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Update now · v${remote.name}")
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onCheckAgain,
                        enabled = !checking,
                        shape = PillShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("update_dialog_check_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Check again")
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_dialog_later_btn")
                    ) {
                        Text(if (hasUpdate) "Later" else "Close")
                    }
                }
            }
        }
    }
}
