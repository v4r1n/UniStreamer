package com.v4r1n.unistreamer.backend.storage

import com.v4r1n.unistreamer.backend.api.CreatorStatusDto
import java.util.UUID
import org.jdbi.v3.core.Jdbi

class LiveStatusStore(private val jdbi: Jdbi) {
    fun findStatuses(uuids: List<UUID>): List<CreatorStatusDto> {
        if (uuids.isEmpty()) return emptyList()
        val requested = uuids.associateBy { it.toString() }
        val live = jdbi.withHandle<Set<String>, Exception> { handle ->
            handle.createQuery(
                """
                SELECT DISTINCT ca.minecraft_uuid
                FROM creator_account ca
                JOIN live_session ls ON ls.creator_account_id = ca.id
                WHERE ca.minecraft_uuid IN (<uuids>)
                  AND ls.status = 'LIVE'
                """.trimIndent(),
            )
                .bindList("uuids", requested.keys)
                .mapTo(String::class.java)
                .set()
        }
        return requested.keys.map { uuid ->
            CreatorStatusDto(
                minecraftUuid = uuid,
                live = uuid in live,
                badge = if (uuid in live) "§c● LIVE" else "",
            )
        }
    }
}
