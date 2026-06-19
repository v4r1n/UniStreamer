package com.v4r1n.unistreamer.backend.storage

import java.time.Duration
import org.jdbi.v3.core.Jdbi

data class StoredRewardRule(
    val id: Long,
    val minimumLiveSeconds: Long,
    val cooldownPolicy: String,
    val commandTemplate: String,
    val autoApprove: Boolean,
)

class RewardCreationStore(private val jdbi: Jdbi) {
    fun rules(): List<StoredRewardRule> =
        jdbi.withHandle<List<StoredRewardRule>, Exception> { handle ->
            handle.createQuery(
                """
                SELECT id, minimum_live_seconds, cooldown_policy, command_template, auto_approve
                FROM reward_rule
                WHERE platform = 'TWITCH' AND enabled = TRUE
                """.trimIndent(),
            )
                .map { rs, _ ->
                    StoredRewardRule(
                        id = rs.getLong("id"),
                        minimumLiveSeconds = rs.getLong("minimum_live_seconds"),
                        cooldownPolicy = rs.getString("cooldown_policy"),
                        commandTemplate = rs.getString("command_template"),
                        autoApprove = rs.getBoolean("auto_approve"),
                    )
                }
                .list()
        }

    fun createRewardAndDeliveryIfAbsent(
        session: RewardCandidateSession,
        rule: StoredRewardRule,
        periodKey: String,
        duration: Duration,
    ) {
        if (duration.seconds < rule.minimumLiveSeconds) return
        jdbi.useTransaction<Exception> { handle ->
            val duplicateCount = handle.createQuery(
                """
                SELECT COUNT(*)
                FROM creator_reward
                WHERE (live_session_id = :session_id AND reward_rule_id = :rule_id)
                   OR (creator_account_id = :creator_account_id AND reward_rule_id = :rule_id AND period_key = :period_key)
                """.trimIndent(),
            )
                .bind("session_id", session.sessionId)
                .bind("creator_account_id", session.creatorAccountId)
                .bind("rule_id", rule.id)
                .bind("period_key", periodKey)
                .mapTo(Int::class.java)
                .one()
            if (duplicateCount > 0) return@useTransaction

            handle.createUpdate(
                """
                INSERT INTO creator_reward (
                    creator_account_id, live_session_id, reward_rule_id, status, period_key
                ) VALUES (
                    :creator_account_id, :live_session_id, :reward_rule_id, :status, :period_key
                )
                """.trimIndent(),
            )
                .bind("creator_account_id", session.creatorAccountId)
                .bind("live_session_id", session.sessionId)
                .bind("reward_rule_id", rule.id)
                .bind("status", if (rule.autoApprove) "APPROVED" else "PENDING_REVIEW")
                .bind("period_key", periodKey)
                .execute()

            val rewardId = handle.createQuery(
                """
                SELECT id FROM creator_reward
                WHERE live_session_id = :session_id AND reward_rule_id = :rule_id
                """.trimIndent(),
            )
                .bind("session_id", session.sessionId)
                .bind("rule_id", rule.id)
                .mapTo(Long::class.java)
                .one()

            if (rule.autoApprove) {
                handle.createUpdate(
                    """
                    INSERT INTO reward_delivery (creator_reward_id, minecraft_uuid, status, command_template)
                    VALUES (:reward_id, :minecraft_uuid, 'PENDING', :command_template)
                    """.trimIndent(),
                )
                    .bind("reward_id", rewardId)
                    .bind("minecraft_uuid", session.minecraftUuid)
                    .bind("command_template", rule.commandTemplate)
                    .execute()
            }
        }
    }
}
