package com.example

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.UsViewModel
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.theme.UsTheme
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateUiState
import com.example.update.GitHubReleaseUpdate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi")
class AppUpdateManagerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun parseBuildNumber_andVersionComparison_handlesBuildTagsCorrectly() {
        assertEquals(12, AppUpdateManager.parseBuildNumber("build-12"))
        assertEquals(12, AppUpdateManager.parseBuildNumber("BUILD_12"))
        assertEquals(15, AppUpdateManager.parseBuildNumber("v1.0.15"))
        assertNull(AppUpdateManager.parseBuildNumber("release-notes"))

        assertTrue(AppUpdateManager.isUpdateNewer(remoteBuildNumber = 12, currentVersionCode = 11))
        assertFalse(AppUpdateManager.isUpdateNewer(remoteBuildNumber = 11, currentVersionCode = 11))
        assertFalse(AppUpdateManager.isUpdateNewer(remoteBuildNumber = 10, currentVersionCode = 11))
    }

    @Test
    fun parseGitHubReleaseJson_extractsApkAssetOnlyWhenNewerAndValid() {
        val releaseJson = """
            {
              "tag_name": "build-12",
              "name": "Us v1.0.12",
              "draft": false,
              "body": "Added smoother Agora calls & auto-update support.",
              "assets": [
                {
                  "name": "checksums.txt",
                  "content_type": "text/plain",
                  "size": 128,
                  "browser_download_url": "https://github.com/rick/us/releases/download/build-12/checksums.txt"
                },
                {
                  "name": "app-debug.apk",
                  "content_type": "application/vnd.android.package-archive",
                  "size": 18874368,
                  "browser_download_url": "https://github.com/rick/us/releases/download/build-12/app-debug.apk"
                }
              ]
            }
        """.trimIndent()

        // Remote build-12 > currentVersionCode 11 -> returns parsed update
        val update = AppUpdateManager.parseGitHubReleaseJson(releaseJson, currentVersionCode = 11)
        assertNotNull(update)
        assertEquals("build-12", update?.tagName)
        assertEquals(12, update?.remoteBuildNumber)
        assertEquals("Us v1.0.12", update?.versionName)
        assertEquals("Added smoother Agora calls & auto-update support.", update?.releaseNotes)
        assertEquals(
            "https://github.com/rick/us/releases/download/build-12/app-debug.apk",
            update?.apkDownloadUrl
        )
        assertEquals(18874368L, update?.apkSizeBytes)

        // Same or older version -> null
        assertNull(AppUpdateManager.parseGitHubReleaseJson(releaseJson, currentVersionCode = 12))
        assertNull(AppUpdateManager.parseGitHubReleaseJson(releaseJson, currentVersionCode = 20))

        // Draft release -> null
        val draftJson = releaseJson.replace("\"draft\": false", "\"draft\": true")
        assertNull(AppUpdateManager.parseGitHubReleaseJson(draftJson, currentVersionCode = 1))
    }

    @Test
    fun createInstallApkIntent_exposesUpdatesCacheViaFileProvider() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val manager = AppUpdateManager(app)
        val updatesDir = File(app.cacheDir, "updates").apply { mkdirs() }
        val apkFile = File(updatesDir, "us-update.apk").apply { writeText("apk-bytes") }

        val intent = manager.createInstallApkIntent(apkFile)
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("application/vnd.android.package-archive", intent.type)
        assertTrue((intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
        assertNotNull(intent.data)
        assertTrue(intent.data.toString().contains("apk_updates"))
        apkFile.delete()
    }

    @Test
    fun viewModel_updateFlow_handlesPermissionResumeDownloadAndInstallIntent() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        val fakeApkFile = File(app.cacheDir, "updates/us-update.apk").apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(256) { 7 })
        }
        val fakeRelease = GitHubReleaseUpdate(
            tagName = "build-12",
            remoteBuildNumber = 12,
            versionName = "Us v1.0.12",
            releaseNotes = "Bug fixes and improvements.",
            apkDownloadUrl = "https://github.com/rick/us/releases/download/build-12/app-debug.apk",
            apkSizeBytes = 256L
        )

        var allowInstall = false
        val fakeManager = object : AppUpdateManager(app) {
            override suspend fun checkForLatestUpdate(
                repoSlug: String,
                currentVersionCode: Int
            ): GitHubReleaseUpdate? = fakeRelease

            override fun canInstallPackages(): Boolean = allowInstall

            override suspend fun downloadApk(
                apkDownloadUrl: String,
                expectedSizeBytes: Long,
                onProgress: (Long, Long) -> Unit
            ): Result<File> {
                onProgress(128L, 256L)
                onProgress(256L, 256L)
                return Result.success(fakeApkFile)
            }

            override fun createInstallApkIntent(apkFile: File): Intent {
                return Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(
                        Uri.parse("content://${app.packageName}.fileprovider/apk_updates/us-update.apk"),
                        "application/vnd.android.package-archive"
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }

        val vm = UsViewModel(app)
        vm.appUpdateManager = fakeManager

        // Unlock with 0112 triggers checkForAppUpdateOnUnlock()
        "0112".forEach { vm.onPinDigit(it.toString()) }
        looper.idleFor(Duration.ofMillis(250))

        assertTrue(vm.isUnlocked.value)
        assertEquals(AppUpdateUiState.Available(fakeRelease), vm.appUpdateState.value)

        // Tap Update Now while unknown-sources permission is not granted -> enters NeedsInstallPermission & requests Settings
        vm.onUpdateNowClicked()
        assertEquals(AppUpdateUiState.NeedsInstallPermission(fakeRelease), vm.appUpdateState.value)
        assertTrue(vm.requestUnknownSourcesSettings.value)
        vm.onUnknownSourcesSettingsLaunched()
        assertFalse(vm.requestUnknownSourcesSettings.value)

        // Grant permission and return from Settings -> automatically downloads APK and emits installer intent
        allowInstall = true
        vm.onUnknownSourcesSettingsReturned()
        looper.idleFor(Duration.ofMillis(200))

        assertEquals(AppUpdateUiState.Hidden, vm.appUpdateState.value)
        val installIntent = vm.pendingUpdateInstallIntent.value
        assertNotNull(installIntent)
        assertEquals(Intent.ACTION_VIEW, installIntent?.action)
        assertEquals("application/vnd.android.package-archive", installIntent?.type)
        fakeApkFile.delete()
    }

    @Test
    fun updateAvailableDialog_rendersStatesAndActionsCorrectly() {
        val release = GitHubReleaseUpdate(
            tagName = "build-14",
            remoteBuildNumber = 14,
            versionName = "Us v1.0.14",
            releaseNotes = "Self-updater test release notes.",
            apkDownloadUrl = "https://github.com/rick/us/releases/download/build-14/app-debug.apk",
            apkSizeBytes = 10_485_760L
        )
        var state by mutableStateOf<AppUpdateUiState>(AppUpdateUiState.Available(release))
        var updatedClicked = false
        var dismissedClicked = false

        composeRule.setContent {
            UsTheme {
                UpdateAvailableDialog(
                    state = state,
                    onConfirmUpdateNow = { updatedClicked = true },
                    onDismissLater = { dismissedClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("update_dialog_title").assertIsDisplayed()
        composeRule.onNodeWithText("Update Available").assertIsDisplayed()
        composeRule.onNodeWithText("Us v1.0.14").assertIsDisplayed()
        composeRule.onNodeWithText("Self-updater test release notes.").assertIsDisplayed()
        composeRule.onNodeWithTag("update_now_button").performClick()
        assertTrue(updatedClicked)

        // Switch to Downloading state -> progress bar & Cancel button visible
        composeRule.runOnUiThread {
            state = AppUpdateUiState.Downloading(
                release = release,
                progress = 0.5f,
                downloadedBytes = 5_242_880L,
                totalBytes = 10_485_760L
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Downloading Update...").assertIsDisplayed()
        composeRule.onNodeWithTag("update_download_progress").assertIsDisplayed()
        composeRule.onNodeWithText("5.0 MB / 10.0 MB").assertIsDisplayed()
        composeRule.onNodeWithTag("update_later_button").performClick()
        assertTrue(dismissedClicked)
    }
}
