package com.v4r1n.unistreamer.core.service

import com.v4r1n.unistreamer.core.model.CreatorPlatform
import com.v4r1n.unistreamer.core.model.LiveSession
import com.v4r1n.unistreamer.core.model.RewardRule
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class RewardEligibilityServiceTest {
    private val now = Instant.parse("2026-06-19T10:00:00Z")
    private val service = RewardEligibilityService(Clock.fixed(now, ZoneOffset.UTC))

    @Test
    fun `live under two hours is not eligible`() {
        val session = sessionStarted(Duration.ofMinutes(119))
        val rule = rule()

        val result = service.evaluate(session, rule, sessionRewardAlreadyExists = false, periodRewardAlreadyExists = false)

        assertFalse(result.eligible)
    }

    @Test
    fun `live at two hours is eligible`() {
        val session = sessionStarted(Duration.ofHours(2))
        val rule = rule()

        val result = service.evaluate(session, rule, sessionRewardAlreadyExists = false, periodRewardAlreadyExists = false)

        assertTrue(result.eligible)
    }

    @Test
    fun `existing session reward blocks duplicate`() {
        val session = sessionStarted(Duration.ofHours(3))
        val rule = rule()

        val result = service.evaluate(session, rule, sessionRewardAlreadyExists = true, periodRewardAlreadyExists = false)

        assertFalse(result.eligible)
    }

    @Test
    fun `existing daily reward blocks duplicate period`() {
        val session = sessionStarted(Duration.ofHours(3))
        val rule = rule()

        val result = service.evaluate(session, rule, sessionRewardAlreadyExists = false, periodRewardAlreadyExists = true)

        assertFalse(result.eligible)
    }

    private fun sessionStarted(duration: Duration) = LiveSession(
        id = 10,
        creatorAccountId = 20,
        platform = CreatorPlatform.TWITCH,
        platformSessionId = "stream-1",
        startedAt = now.minus(duration),
    )

    private fun rule() = RewardRule(
        id = 30,
        key = "twitch-two-hours",
        platform = CreatorPlatform.TWITCH,
        commandTemplate = "lp user {player} permission settemp unistreamer.creator true 1d",
    )
}
