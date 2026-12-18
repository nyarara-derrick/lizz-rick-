package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.theme.CrispWhiteText
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LavenderPinkHighlight
import com.example.ui.theme.OrchidPrimary
import com.example.ui.theme.RoyalAmethystSurface
import com.example.ui.theme.RoyalAmethystSurfaceHigh
import com.example.ui.theme.RoyalOutline
import com.example.ui.theme.RoyalVioletContainer
import com.example.ui.theme.SoftLilacText
import com.example.update.AppUpdateUiState
import java.util.Locale

@Composable
fun UpdateAvailableDialog(
    state: AppUpdateUiState,
    onConfirmUpdateNow: () -> Unit,
    onDismissLater: () -> Unit
) {
    val release = when (state) {
        AppUpdateUiState.Hidden -> return
        is AppUpdateUiState.Available -> state.release
        is AppUpdateUiState.NeedsInstallPermission -> state.release
        is AppUpdateUiState.Downloading -> state.release
        is AppUpdateUiState.Error -> state.release
    }

    val isDownloading = state is AppUpdateUiState.Downloading
    val isPermissionNeeded = state is AppUpdateUiState.NeedsInstallPermission

    AlertDialog(
        onDismissRequest = {
            if (!isDownloading) onDismissLater()
        },
        containerColor = RoyalAmethystSurface,
        titleContentColor = CrispWhiteText,
        textContentColor = SoftLilacText,
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = RoyalVioletContainer,
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = if (isPermissionNeeded) Icons.Filled.Security else Icons.Filled.SystemUpdate,
                    contentDescription = if (isPermissionNeeded) "Install permission required" else "App update available",
                    tint = LavenderPinkHighlight
                )
            }
        },
        title = {
            Text(
                text = when (state) {
                    is AppUpdateUiState.Downloading -> "Downloading Update..."
                    is AppUpdateUiState.NeedsInstallPermission -> "Allow App Installs"
                    else -> "Update Available"
                },
                style = MaterialTheme.typography.titleLarge,
                color = CrispWhiteText,
                modifier = Modifier.testTag("update_dialog_title")
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("update_available_dialog")
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = RoyalVioletContainer,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, OrchidPrimary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = release.versionName,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = LavenderPinkHighlight,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Current: v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftLilacText.copy(alpha = 0.8f)
                    )
                }

                when (state) {
                    is AppUpdateUiState.Downloading -> {
                        if (state.progress != null) {
                            LinearProgressIndicator(
                                progress = { state.progress.coerceIn(0f, 1f) },
                                color = LavenderPinkHighlight,
                                trackColor = RoyalAmethystSurfaceHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .testTag("update_download_progress")
                            )
                        } else {
                            LinearProgressIndicator(
                                color = LavenderPinkHighlight,
                                trackColor = RoyalAmethystSurfaceHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .testTag("update_download_progress")
                            )
                        }
                        val progressText = if (state.totalBytes > 0L) {
                            "${formatMegabytes(state.downloadedBytes)} / ${formatMegabytes(state.totalBytes)}"
                        } else if (state.downloadedBytes > 0L) {
                            "Downloaded ${formatMegabytes(state.downloadedBytes)}"
                        } else {
                            "Connecting to GitHub Releases..."
                        }
                        Text(
                            text = progressText,
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricLavender,
                            modifier = Modifier.testTag("update_download_status")
                        )
                    }

                    is AppUpdateUiState.NeedsInstallPermission -> {
                        Text(
                            text = "Enable \"Allow from this source\" in Android Settings so Us can install ${release.versionName}. Downloading will resume automatically when you return.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrispWhiteText
                        )
                    }

                    else -> {
                        Surface(
                            color = RoyalAmethystSurfaceHigh,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, RoyalOutline.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .heightIn(max = 180.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = release.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrispWhiteText,
                                    modifier = Modifier.testTag("update_release_notes")
                                )
                            }
                        }
                        if (state is AppUpdateUiState.Error) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorBlush,
                                modifier = Modifier.testTag("update_error_message")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isDownloading) {
                Button(
                    onClick = onConfirmUpdateNow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrchidPrimary,
                        contentColor = CrispWhiteText
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("update_now_button")
                ) {
                    Text(
                        text = if (isPermissionNeeded) "Open Settings" else "Update Now",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissLater,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("update_later_button")
            ) {
                Text(
                    text = if (isDownloading) "Cancel" else "Later",
                    color = SoftLilacText
                )
            }
        }
    )
}

private fun formatMegabytes(bytes: Long): String {
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
