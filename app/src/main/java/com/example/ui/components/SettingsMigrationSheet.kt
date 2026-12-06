package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.FirebaseSyncManager
import com.example.data.remote.SyncStatusKind
import com.example.data.remote.SyncStatusUi
import com.example.ui.AppIconOption
import com.example.ui.MigrationUiStatus
import com.example.ui.theme.CrispWhiteText
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LavenderPinkHighlight
import com.example.ui.theme.OrchidPrimary
import com.example.ui.theme.RoyalAmethystSurface
import com.example.ui.theme.RoyalAmethystSurfaceHigh
import com.example.ui.theme.RoyalOutline
import com.example.ui.theme.RoyalVelvetBackground
import com.example.ui.theme.RoyalVioletContainer
import com.example.ui.theme.SoftLilacText
import com.example.ui.theme.SoftSuccess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsMigrationSheet(
    selectedIconKey: String,
    migrationStatus: MigrationUiStatus,
    syncStatus: SyncStatusUi,
    onSyncNow: () -> Unit,
    onSelectAppIcon: (String) -> Unit,
    onExportVault: (Uri) -> Unit,
    onImportVault: (Uri) -> Unit,
    onClearMigrationStatus: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            onExportVault(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportVault(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            onClearMigrationStatus()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = RoyalAmethystSurface,
        contentColor = CrispWhiteText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = null,
                    tint = LavenderPinkHighlight,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "Vault Settings & Backup",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrispWhiteText
                    )
                    Text(
                        text = "Customize app icon, live cloud sync, or transfer via ZIP",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftLilacText
                    )
                }
            }

            // Section 0: Real-Time Two-Way Cloud Sync
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RoyalAmethystSurfaceHigh,
                border = BorderStroke(1.dp, OrchidPrimary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_cloud_sync_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val dotColor = when (syncStatus.kind) {
                        SyncStatusKind.SYNCED -> SoftSuccess
                        SyncStatusKind.SYNCING -> LavenderPinkHighlight
                        SyncStatusKind.OFFLINE -> SoftLilacText
                        SyncStatusKind.NOTICE -> ErrorBlush
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(dotColor, CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Shared Couple Sync • ${syncStatus.label}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = CrispWhiteText
                        )
                        Text(
                            text = "${syncStatus.detail} (${FirebaseSyncManager.COUPLE_ID})",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftLilacText
                        )
                    }
                    OutlinedButton(
                        onClick = onSyncNow,
                        enabled = syncStatus.kind != SyncStatusKind.SYNCING,
                        border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("sync_now_button")
                    ) {
                        Text("Sync Now", color = LavenderPinkHighlight)
                    }
                }
            }

            // Section 1: Switchable App Icon
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Change App Icon",
                    style = MaterialTheme.typography.titleMedium,
                    color = LavenderPinkHighlight
                )
                Text(
                    text = "Pick your launcher icon anytime (your device home screen refreshes within a few seconds).",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftLilacText
                )

                AppIconOption.entries.forEach { option ->
                    val isSelected = selectedIconKey == option.key
                    Surface(
                        onClick = { onSelectAppIcon(option.key) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) RoyalVioletContainer else RoyalAmethystSurfaceHigh,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) LavenderPinkHighlight else RoyalOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_icon_option_${option.key}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(RoyalVelvetBackground, CircleShape)
                            ) {
                                when (option) {
                                    AppIconOption.BUTTERFLY -> ButterflyMark(
                                        modifier = Modifier.size(28.dp),
                                        animated = false
                                    )
                                    AppIconOption.HEART -> Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = LavenderPinkHighlight,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    AppIconOption.COUPLE -> Icon(
                                        imageVector = Icons.Filled.Group,
                                        contentDescription = null,
                                        tint = ElectricLavender,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    AppIconOption.CUSTOM_PHOTO -> Icon(
                                        imageVector = Icons.Filled.PhotoCamera,
                                        contentDescription = null,
                                        tint = SoftLilacText,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = CrispWhiteText
                                )
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftLilacText
                                )
                            }

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Active app icon",
                                    tint = LavenderPinkHighlight,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = RoyalOutline)

            // Section 2: Cross-Phone Migration (Export / Import ZIP)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Transfer to New Phone (Export / Import Vault)",
                    style = MaterialTheme.typography.titleMedium,
                    color = LavenderPinkHighlight
                )
                Text(
                    text = "Packs all 1,000 Love Jar notes (including read & favorite progress), Open When letters, Our Story milestones, Love Album photos, voice notes, and countdowns into a single .zip file.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftLilacText
                )

                when (migrationStatus) {
                    is MigrationUiStatus.Working -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = RoyalAmethystSurfaceHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = LavenderPinkHighlight,
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    text = "Processing your vault backup...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CrispWhiteText
                                )
                            }
                        }
                    }
                    is MigrationUiStatus.Success -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SoftSuccess.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SoftSuccess.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("migration_success_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = SoftSuccess,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = migrationStatus.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrispWhiteText
                                )
                            }
                        }
                    }
                    is MigrationUiStatus.Error -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ErrorBlush.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ErrorBlush.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = ErrorBlush,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = migrationStatus.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrispWhiteText
                                )
                            }
                        }
                    }
                    MigrationUiStatus.Idle -> Unit
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { exportLauncher.launch("Us_Vault_Backup.zip") },
                        enabled = migrationStatus !is MigrationUiStatus.Working,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrchidPrimary,
                            contentColor = CrispWhiteText
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("export_vault_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Upload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export ZIP")
                    }

                    OutlinedButton(
                        onClick = {
                            importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                        },
                        enabled = migrationStatus !is MigrationUiStatus.Working,
                        border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("import_vault_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            tint = LavenderPinkHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import ZIP", color = LavenderPinkHighlight)
                    }
                }
            }
        }
    }
}
