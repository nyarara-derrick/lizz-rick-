package com.example.rtc

import io.agora.media.RtcTokenBuilder2

sealed interface AgoraJoinTokenResolution {
    data class Generated(val token: String) : AgoraJoinTokenResolution
    data class TempTokenFallback(val token: String) : AgoraJoinTokenResolution
    data object TestingMode : AgoraJoinTokenResolution
    data class Failed(val reason: String) : AgoraJoinTokenResolution
}

object AgoraRtcTokenGenerator {
    const val PLACEHOLDER_APP_ID = "YOUR_AGORA_APP_ID"
    const val PLACEHOLDER_APP_CERTIFICATE = "YOUR_AGORA_APP_CERTIFICATE"
    const val PLACEHOLDER_TEMP_TOKEN = "YOUR_AGORA_TEMP_TOKEN"
    const val DEFAULT_EXPIRE_SECONDS = 3600 // 3600s expiration per call session

    fun isConfiguredCredential(value: String?, placeholder: String): Boolean {
        val trimmed = value?.trim().orEmpty()
        return trimmed.isNotEmpty() && trimmed != placeholder
    }

    fun buildRtcToken(
        appId: String,
        appCertificate: String,
        channelName: String,
        uid: Int = 0,
        tokenExpireSeconds: Int = DEFAULT_EXPIRE_SECONDS,
        privilegeExpireSeconds: Int = DEFAULT_EXPIRE_SECONDS
    ): String {
        val cleanAppId = appId.trim()
        val cleanCert = appCertificate.trim()
        val cleanChannel = channelName.trim()
        require(isConfiguredCredential(cleanAppId, PLACEHOLDER_APP_ID)) {
            "AGORA_APP_ID is missing or placeholder"
        }
        require(isConfiguredCredential(cleanCert, PLACEHOLDER_APP_CERTIFICATE)) {
            "AGORA_APP_CERTIFICATE is missing or placeholder"
        }
        require(cleanChannel.isNotEmpty()) {
            "Channel name must not be blank"
        }

        val builder = RtcTokenBuilder2()
        val token = builder.buildTokenWithUid(
            cleanAppId,
            cleanCert,
            cleanChannel,
            uid,
            RtcTokenBuilder2.Role.ROLE_PUBLISHER,
            tokenExpireSeconds,
            privilegeExpireSeconds
        )
        require(token.isNotBlank()) {
            "RtcTokenBuilder2 returned an empty token (verify 32-char hex App ID & Certificate)"
        }
        return token
    }

    fun resolveJoinToken(
        appId: String?,
        appCertificate: String?,
        tempToken: String?,
        channelName: String,
        uid: Int = 0
    ): AgoraJoinTokenResolution {
        val cleanAppId = appId?.trim().orEmpty()
        val cleanCert = appCertificate?.trim().orEmpty()
        val cleanTemp = tempToken?.trim().orEmpty()

        if (isConfiguredCredential(cleanAppId, PLACEHOLDER_APP_ID) &&
            isConfiguredCredential(cleanCert, PLACEHOLDER_APP_CERTIFICATE)
        ) {
            return runCatching {
                buildRtcToken(
                    appId = cleanAppId,
                    appCertificate = cleanCert,
                    channelName = channelName,
                    uid = uid
                )
            }.fold(
                onSuccess = { AgoraJoinTokenResolution.Generated(it) },
                onFailure = { err ->
                    if (isConfiguredCredential(cleanTemp, PLACEHOLDER_TEMP_TOKEN)) {
                        AgoraJoinTokenResolution.TempTokenFallback(cleanTemp)
                    } else {
                        AgoraJoinTokenResolution.Failed(
                            err.localizedMessage ?: "Failed to mint RTC token"
                        )
                    }
                }
            )
        }

        if (isConfiguredCredential(cleanTemp, PLACEHOLDER_TEMP_TOKEN)) {
            return AgoraJoinTokenResolution.TempTokenFallback(cleanTemp)
        }

        return AgoraJoinTokenResolution.TestingMode
    }
}
