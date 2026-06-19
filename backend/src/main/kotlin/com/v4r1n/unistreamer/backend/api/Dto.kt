package com.v4r1n.unistreamer.backend.api

import kotlinx.serialization.Serializable

@Serializable
data class ErrorResponse(val error: String)

@Serializable
data class HealthResponse(
    val status: String,
    val service: String,
    val version: String,
)

@Serializable
data class DeviceLinkStartRequest(val minecraftUuid: String)

@Serializable
data class DeviceLinkStartResponse(
    val requestId: String,
    val userCode: String,
    val verificationUri: String,
    val expiresIn: Long,
    val interval: Int,
)

@Serializable
data class DeviceLinkStatusResponse(
    val requestId: String,
    val status: String,
    val platformAccountId: String? = null,
    val platformLogin: String? = null,
    val error: String? = null,
)

@Serializable
data class TwitchUnlinkRequest(val minecraftUuid: String)

@Serializable
data class TwitchUnlinkResponse(val unlinked: Boolean)

@Serializable
data class CreatorStatusResponse(val creators: List<CreatorStatusDto>)

@Serializable
data class CreatorStatusDto(
    val minecraftUuid: String,
    val live: Boolean,
    val badge: String,
)

@Serializable
data class ClaimDeliveryRequest(
    val minecraftUuid: String,
    val serverId: String,
    val limit: Int = 10,
)

@Serializable
data class ClaimDeliveryResponse(val deliveries: List<ClaimedDeliveryDto>)

@Serializable
data class ClaimedDeliveryDto(
    val deliveryId: Long,
    val command: String,
)

@Serializable
data class CompleteDeliveryRequest(
    val success: Boolean,
    val message: String? = null,
)
