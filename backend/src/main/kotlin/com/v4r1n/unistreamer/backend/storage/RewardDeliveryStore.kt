package com.v4r1n.unistreamer.backend.storage

import com.v4r1n.unistreamer.backend.api.ClaimedDeliveryDto
import java.time.Instant
import java.util.UUID
import org.jdbi.v3.core.Jdbi

class RewardDeliveryStore(private val jdbi: Jdbi) {
    fun claim(minecraftUuid: UUID, serverId: String, limit: Int): List<ClaimedDeliveryDto> =
        jdbi.inTransaction<List<ClaimedDeliveryDto>, Exception> { handle ->
            val rows = handle.createQuery(
                """
                SELECT id, command_template
                FROM reward_delivery
                WHERE minecraft_uuid = :minecraft_uuid
                  AND status = 'PENDING'
                ORDER BY id
                LIMIT :limit
                FOR UPDATE
                """.trimIndent(),
            )
                .bind("minecraft_uuid", minecraftUuid.toString())
                .bind("limit", limit.coerceIn(1, 25))
                .map { rs, _ -> rs.getLong("id") to rs.getString("command_template") }
                .list()

            if (rows.isEmpty()) return@inTransaction emptyList()

            val ids = rows.map { it.first }
            handle.createUpdate(
                """
                UPDATE reward_delivery
                SET status = 'CLAIMED', claimed_by_server = :server_id, claimed_at = :claimed_at
                WHERE id IN (<ids>) AND status = 'PENDING'
                """.trimIndent(),
            )
                .bind("server_id", serverId)
                .bind("claimed_at", Instant.now())
                .bindList("ids", ids)
                .execute()

            rows.map { (id, command) -> ClaimedDeliveryDto(deliveryId = id, command = command) }
        }

    fun complete(deliveryId: Long, success: Boolean, message: String?) {
        jdbi.useHandle<Exception> { handle ->
            handle.createUpdate(
                """
                UPDATE reward_delivery
                SET status = :status,
                    delivered_at = CASE WHEN :success THEN :now ELSE delivered_at END,
                    failure_reason = CASE WHEN :success THEN NULL ELSE :message END
                WHERE id = :id AND status = 'CLAIMED'
                """.trimIndent(),
            )
                .bind("status", if (success) "DELIVERED" else "FAILED")
                .bind("success", success)
                .bind("now", Instant.now())
                .bind("message", message)
                .bind("id", deliveryId)
                .execute()
        }
    }
}
