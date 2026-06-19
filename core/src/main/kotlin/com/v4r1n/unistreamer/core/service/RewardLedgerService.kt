package com.v4r1n.unistreamer.core.service

import com.v4r1n.unistreamer.core.model.CreatorReward
import com.v4r1n.unistreamer.core.model.LiveSession
import com.v4r1n.unistreamer.core.model.RewardRule
import com.v4r1n.unistreamer.core.model.RewardStatus
import java.time.Clock
import java.time.Instant

interface RewardLedgerRepository {
    fun existsForSession(liveSessionId: Long, rewardRuleId: Long): Boolean
    fun existsForPeriod(creatorAccountId: Long, rewardRuleId: Long, periodKey: String): Boolean
    fun saveReward(reward: CreatorReward, commandTemplate: String): CreatorReward
}

class RewardLedgerService(
    private val eligibilityService: RewardEligibilityService,
    private val repository: RewardLedgerRepository,
    private val clock: Clock,
) {
    fun createIfEligible(session: LiveSession, rule: RewardRule): CreatorReward? {
        val periodKey = eligibilityService.periodKey(rule.cooldown, Instant.now(clock))
        val check = eligibilityService.evaluate(
            session = session,
            rule = rule,
            sessionRewardAlreadyExists = repository.existsForSession(session.id, rule.id),
            periodRewardAlreadyExists = repository.existsForPeriod(session.creatorAccountId, rule.id, periodKey),
        )
        if (!check.eligible) return null

        val reward = CreatorReward(
            creatorAccountId = session.creatorAccountId,
            liveSessionId = session.id,
            rewardRuleId = rule.id,
            status = if (rule.autoApprove) RewardStatus.APPROVED else RewardStatus.PENDING_REVIEW,
            periodKey = check.periodKey,
            createdAt = Instant.now(clock),
        )
        return repository.saveReward(reward, rule.commandTemplate)
    }
}
