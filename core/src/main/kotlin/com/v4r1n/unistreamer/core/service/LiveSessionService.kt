package com.v4r1n.unistreamer.core.service

import com.v4r1n.unistreamer.core.model.CreatorPlatform
import com.v4r1n.unistreamer.core.model.LiveSession
import com.v4r1n.unistreamer.core.model.LiveSessionStatus
import java.time.Instant

interface LiveSessionRepository {
    fun findOpenSession(creatorAccountId: Long, platform: CreatorPlatform): LiveSession?
    fun findByPlatformSessionId(platform: CreatorPlatform, platformSessionId: String): LiveSession?
    fun save(session: LiveSession): LiveSession
}

class LiveSessionService(private val repository: LiveSessionRepository) {
    fun recordGoLive(
        creatorAccountId: Long,
        platform: CreatorPlatform,
        platformSessionId: String,
        startedAt: Instant,
    ): LiveSession {
        require(platformSessionId.isNotBlank()) { "Platform session id cannot be blank" }
        repository.findByPlatformSessionId(platform, platformSessionId)?.let { return it }
        repository.findOpenSession(creatorAccountId, platform)?.let { return it }

        return repository.save(
            LiveSession(
                creatorAccountId = creatorAccountId,
                platform = platform,
                platformSessionId = platformSessionId,
                startedAt = startedAt,
            ),
        )
    }

    fun recordOffline(session: LiveSession, endedAt: Instant): LiveSession {
        if (session.status != LiveSessionStatus.LIVE) return session
        val safeEnd = if (endedAt.isBefore(session.startedAt)) session.startedAt else endedAt
        return repository.save(session.copy(endedAt = safeEnd, status = LiveSessionStatus.OFFLINE))
    }
}
