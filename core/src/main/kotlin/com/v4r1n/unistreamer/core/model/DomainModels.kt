package com.v4r1n.unistreamer.core.model

import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant
import java.util.UUID

enum class CreatorPlatform {
    TWITCH,
    YOUTUBE,
    TIKTOK,
}

enum class LiveSessionStatus {
    LIVE,
    OFFLINE,
    CANCELLED,
}

enum class RewardStatus {
    PENDING,
    APPROVED,
    PENDING_REVIEW,
    REJECTED,
}

enum class DeliveryStatus {
    PENDING,
    CLAIMED,
    DELIVERED,
    FAILED,
    REJECTED,
}

enum class RewardCooldown {
    SESSION_ONLY,
    DAILY,
    WEEKLY,
}

data class CreatorAccount(
    val id: Long = 0,
    val minecraftUuid: UUID,
    val platform: CreatorPlatform,
    val platformAccountId: String,
    val platformLogin: String,
    val displayName: String,
    val createdAt: Instant = Instant.EPOCH,
)

data class LiveSession(
    val id: Long = 0,
    val creatorAccountId: Long,
    val platform: CreatorPlatform,
    val platformSessionId: String,
    val startedAt: Instant,
    val endedAt: Instant? = null,
    val status: LiveSessionStatus = LiveSessionStatus.LIVE,
) {
    fun durationUntil(now: Instant): Duration {
        val end = endedAt ?: now
        return Duration.between(startedAt, end).coerceAtLeast(Duration.ZERO)
    }
}

data class RewardRule(
    val id: Long = 0,
    val key: String,
    val platform: CreatorPlatform,
    val enabled: Boolean = true,
    val minimumLiveDuration: Duration = Duration.ofHours(2),
    val cooldown: RewardCooldown = RewardCooldown.DAILY,
    val commandTemplate: String,
    val autoApprove: Boolean = true,
)

data class CreatorReward(
    val id: Long = 0,
    val creatorAccountId: Long,
    val liveSessionId: Long,
    val rewardRuleId: Long,
    val status: RewardStatus,
    val periodKey: String,
    val createdAt: Instant,
)

data class RewardDelivery(
    val id: Long = 0,
    val creatorRewardId: Long,
    val minecraftUuid: UUID,
    val status: DeliveryStatus,
    val commandTemplate: String,
    val claimedByServer: String? = null,
    val claimedAt: Instant? = null,
    val deliveredAt: Instant? = null,
)

@Serializable
data class CreatorLiveStatus(
    val minecraftUuid: String,
    val live: Boolean,
    val badge: String,
)
