package com.example

import com.example.rtc.AgoraJoinTokenResolution
import com.example.rtc.AgoraRtcTokenGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgoraRtcTokenGeneratorTest {
    private val sampleAppId = "970CA35de60c44645bbae8a215061b33"
    private val sampleCert = "5CFd2fd1755d40ecb72977518be15d3b"

    @Test
    fun buildRtcToken_generatesAccessToken2Format007_with3600sExpire() {
        assertEquals(3600, AgoraRtcTokenGenerator.DEFAULT_EXPIRE_SECONDS)
        assertEquals("rick_lizz_2026_12_01_call", com.example.data.remote.CallSessionState.DEFAULT_CHANNEL_NAME)

        val token = AgoraRtcTokenGenerator.buildRtcToken(
            appId = sampleAppId,
            appCertificate = sampleCert,
            channelName = com.example.data.remote.CallSessionState.DEFAULT_CHANNEL_NAME,
            uid = 0,
            tokenExpireSeconds = AgoraRtcTokenGenerator.DEFAULT_EXPIRE_SECONDS,
            privilegeExpireSeconds = AgoraRtcTokenGenerator.DEFAULT_EXPIRE_SECONDS
        )

        assertTrue("Expected AccessToken2 v007 prefix, got: $token", token.startsWith("007"))
        assertTrue("Expected non-trivial token length", token.length > 40)
    }

    @Test
    fun resolveJoinToken_prefersOnDeviceCertificateOverTempToken() {
        val resolution = AgoraRtcTokenGenerator.resolveJoinToken(
            appId = sampleAppId,
            appCertificate = sampleCert,
            tempToken = "legacy_temp_token",
            channelName = com.example.data.remote.CallSessionState.DEFAULT_CHANNEL_NAME,
            uid = 0
        )

        assertTrue(resolution is AgoraJoinTokenResolution.Generated)
        val generated = resolution as AgoraJoinTokenResolution.Generated
        assertTrue(generated.token.startsWith("007"))
    }

    @Test
    fun resolveJoinToken_fallsBackCleanlyWhenCertificateMissing() {
        val tempFallback = AgoraRtcTokenGenerator.resolveJoinToken(
            appId = sampleAppId,
            appCertificate = "",
            tempToken = "temp_token_value",
            channelName = com.example.data.remote.CallSessionState.DEFAULT_CHANNEL_NAME
        )
        assertEquals(AgoraJoinTokenResolution.TempTokenFallback("temp_token_value"), tempFallback)

        val testingMode = AgoraRtcTokenGenerator.resolveJoinToken(
            appId = sampleAppId,
            appCertificate = AgoraRtcTokenGenerator.PLACEHOLDER_APP_CERTIFICATE,
            tempToken = "",
            channelName = com.example.data.remote.CallSessionState.DEFAULT_CHANNEL_NAME
        )
        assertEquals(AgoraJoinTokenResolution.TestingMode, testingMode)
    }
}
