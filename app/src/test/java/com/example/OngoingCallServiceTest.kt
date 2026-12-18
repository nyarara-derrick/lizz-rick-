package com.example

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.ServiceInfo
import androidx.test.core.app.ApplicationProvider
import com.example.rtc.AgoraCallManager
import com.example.rtc.OngoingCallService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OngoingCallServiceTest {

    @Test
    fun resolveForegroundServiceType_respectsGrantedPermissionsForVoiceAndVideoCalls() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val shadowApp = Shadows.shadowOf(app)

        // Voice call with RECORD_AUDIO granted -> MICROPHONE only
        shadowApp.grantPermissions(Manifest.permission.RECORD_AUDIO)
        shadowApp.denyPermissions(Manifest.permission.CAMERA)
        assertEquals(
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
            OngoingCallService.resolveForegroundServiceType(app, isVideo = false)
        )

        // Video call WITHOUT CAMERA permission -> falls back strictly to MICROPHONE (no SecurityException)
        assertEquals(
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
            OngoingCallService.resolveForegroundServiceType(app, isVideo = true)
        )

        // Video call WITH CAMERA + RECORD_AUDIO granted -> MICROPHONE | CAMERA
        shadowApp.grantPermissions(Manifest.permission.CAMERA)
        assertEquals(
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA,
            OngoingCallService.resolveForegroundServiceType(app, isVideo = true)
        )

        // Neither granted -> 0
        shadowApp.denyPermissions(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        assertEquals(
            0,
            OngoingCallService.resolveForegroundServiceType(app, isVideo = true)
        )
    }

    @Test
    fun agoraCallManager_joinAndLeaveCall_startsAndStopsOngoingCallService() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
        val shadowApp = Shadows.shadowOf(app)
        while (shadowApp.nextStartedService != null) {
            // Drain any previously queued service intents
        }

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        try {
            val manager = AgoraCallManager(app, scope)
            manager.joinCall("rick_lizz_2026_12_01_call", isVideo = false)

            val startedIntent = shadowApp.nextStartedService
            assertNotNull(startedIntent)
            assertEquals(OngoingCallService::class.java.name, startedIntent?.component?.className)
            assertEquals(OngoingCallService.ACTION_START_OR_UPDATE, startedIntent?.action)

            manager.leaveCall()
            val stoppedIntent = shadowApp.nextStoppedService
            assertNotNull(stoppedIntent)
            assertEquals(OngoingCallService::class.java.name, stoppedIntent?.component?.className)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun ongoingCallService_promotesToForegroundWithEndCallAction_andStopsOnEndAction() {
        runBlocking {
            val app = ApplicationProvider.getApplicationContext<Application>()
            Shadows.shadowOf(app).grantPermissions(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.CAMERA
            )

            val startIntent = Intent(app, OngoingCallService::class.java).apply {
                action = OngoingCallService.ACTION_START_OR_UPDATE
                putExtra(OngoingCallService.EXTRA_PEER_NAME, "Lizz")
                putExtra(OngoingCallService.EXTRA_IS_VIDEO, true)
                putExtra(OngoingCallService.EXTRA_STATUS_LABEL, "Ongoing video call • Tap to return")
            }

            val controller = Robolectric.buildService(OngoingCallService::class.java, startIntent)
            val service = controller.create().startCommand(0, 0).get()
            val shadowService = Shadows.shadowOf(service)

            assertTrue(OngoingCallService.isRunning)
            assertEquals(
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA,
                OngoingCallService.lastForegroundServiceTypes
            )

            val notification = shadowService.lastForegroundNotification
            assertNotNull(notification)
            assertEquals(OngoingCallService.CHANNEL_ID, notification.channelId)
            assertTrue(notification.actions.any { it.title?.toString() == "End Call" })

            var endRequested = false
            val listenerJob = launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                OngoingCallService.endCallRequests.first()
                endRequested = true
            }

            val endIntent = Intent(app, OngoingCallService::class.java).apply {
                action = OngoingCallService.ACTION_END_CALL
            }
            service.onStartCommand(endIntent, 0, 1)

            assertFalse(OngoingCallService.isRunning)
            assertTrue(shadowService.isForegroundStopped)
            assertTrue(shadowService.isStoppedBySelf)
            kotlinx.coroutines.yield()
            assertTrue(endRequested)
            listenerJob.cancel()
            controller.destroy()
        }
    }
}
