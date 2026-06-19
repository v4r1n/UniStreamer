package com.v4r1n.unistreamer.backend.storage

import java.time.Instant
import org.jdbi.v3.core.Jdbi

data class RewardCandidateSession(
    val sessionId: Long,
    val creatorAccountId: Long,
    val minecraftUuid: String,
    val startedAt: Instant,
    val endedAt: Instant?,
)

class LiveSessionStore(private val jdbi: Jdbi) {
    fun recordLive(creatorAccountId: Long, platformSessionId: String, startedAt: Instant) {
        jdbi.useHandle<Exception> { handle ->
            handle.createUpdate(
                """
                INSERT INTO live_session (
                    creator_account_id, platform, platform_session_id, started_at, status, last_seen_at
                ) VALUES (
                    :creator_account_id, 'TWITCH', :platform_session_id, :started_at, 'LIVE', :last_seen_at
                )
                ON DUPLICATE KEY UPDATE
                    status = 'LIVE',
                    last_seen_at = VALUES(last_seen_at)
                """.trimIndent(),
            )
                .bind("creator_account_id", creatorAccountId)
                .bind("platform_session_id", platformSessionId)
                .bind("started_at", startedAt)
                .bind("last_seen_at", Instant.now())
                .execute()
        }
    }

    fun recordOffline(creatorAccountId: Long, endedAt: Instant) {
        jdbi.useHandle<Exception> { handle ->
            handle.createUpdate(
                """
                UPDATE live_session
                SET status = 'OFFLINE',
                    ended_at = CASE WHEN ended_at IS NULL THEN :ended_at ELSE ended_at END,
                    last_seen_at = :ended_at
                WHERE creator_account_id = :creator_account_id
                  AND platform = 'TWITCH'
                  AND status = 'LIVE'
                """.trimIndent(),
            )
                .bind("creator_account_id", creatorAccountId)
                .bind("ended_at", endedAt)
                .execute()
        }
    }

    fun rewardCandidates(): List<RewardCandidateSession> =
        jdbi.withHandle<List<RewardCandidateSession>, Exception> { handle ->
            handle.createQuery(
                """
                SELECT ls.id, ls.creator_account_id, ca.minecraft_uuid, ls.started_at, ls.ended_at
                FROM live_session ls
                JOIN creator_account ca ON ca.id = ls.creator_account_id
                WHERE ls.platform = 'TWITCH'
                  AND ls.status IN ('LIVE', 'OFFLINE')
                """.trimIndent(),
            )
                .map { rs, _ ->
                    RewardCandidateSession(
                        sessionId = rs.getLong("id"),
                        creatorAccountId = rs.getLong("creator_account_id"),
                        minecraftUuid = rs.getString("minecraft_uuid"),
                        startedAt = rs.getTimestamp("started_at").toInstant(),
                        endedAt = rs.getTimestamp("ended_at")?.toInstant(),
                    )
                }
                .list()
        }
}
