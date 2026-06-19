package com.v4r1n.unistreamer.core.service

import com.v4r1n.unistreamer.core.model.LiveSession
import com.v4r1n.unistreamer.core.model.LiveSessionStatus
import com.v4r1n.unistreamer.core.model.RewardCooldown
import com.v4r1n.unistreamer.core.model.RewardRule
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

data class EligibilityCheck(
    val eligible: Boolean,
    val reason: String,
    val periodKey: String,
)

class RewardEligibilityService(
    private val clock: Clock,
    private val zoneId: ZoneId = ZoneId.of("Asia/Bangkok"),
) {
    fun evaluate(
        session: LiveSession,
        rule: RewardRule,
        sessionRewardAlreadyExists: Boolean,
        periodRewardAlreadyExists: Boolean,
    ): EligibilityCheck {
        val now = Instant.now(clock)
        val periodKey = periodKey(rule.cooldown, now)

        if (!rule.enabled) return EligibilityCheck(false, "rule_disabled", periodKey)
        if (session.status == LiveSessionStatus.CANCELLED) return EligibilityCheck(false, "session_cancelled", periodKey)
        if (session.durationUntil(now) < rule.minimumLiveDuration) return EligibilityCheck(false, "duration_too_short", periodKey)
        if (sessionRewardAlreadyExists) return EligibilityCheck(false, "session_reward_exists", periodKey)
        if (periodRewardAlreadyExists) return EligibilityCheck(false, "period_reward_exists", periodKey)

        return EligibilityCheck(true, "eligible", periodKey)
    }

    fun periodKey(cooldown: RewardCooldown, instant: Instant): String {
        val date = instant.atZone(zoneId).toLocalDate()
        return when (cooldown) {
            RewardCooldown.SESSION_ONLY -> "session"
            RewardCooldown.DAILY -> DateTimeFormatter.ISO_LOCAL_DATE.format(date)
            RewardCooldown.WEEKLY -> {
                val fields = WeekFields.of(Locale.US)
                "${date.get(fields.weekBasedYear())}-W${date.get(fields.weekOfWeekBasedYear()).toString().padStart(2, '0')}"
            }
        }
    }
}
