package com.v4r1n.unistreamer.backend.twitch

import com.v4r1n.unistreamer.backend.config.BackendConfig
import com.v4r1n.unistreamer.backend.storage.Database
import com.v4r1n.unistreamer.backend.storage.RewardCandidateSession
import com.v4r1n.unistreamer.backend.storage.StoredCreatorAccount
import com.v4r1n.unistreamer.backend.storage.StoredRewardRule
import com.v4r1n.unistreamer.backend.util.TokenEncryptionService
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.logging.Logger

class TwitchReconcileService(
    private val config: BackendConfig,
    private val database: Database,
    private val encryption: TokenEncryptionService,
    private val httpClient: HttpClient = HttpClient(CIO),
) {
    private val log = Logger.getLogger(TwitchReconcileService::class.java.name)
    private val json = Json { ignoreUnknownKeys = true }
    private val executor: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor {
        Thread(it, "UniStreamer-Twitch-Reconcile").apply { isDaemon = true }
    }
    private val zoneId = ZoneId.of("Asia/Bangkok")

    fun start() {
        executor.scheduleWithFixedDelay(
            { runCatching { runBlocking { reconcileOnce() } }.onFailure { log.warning("Twitch reconcile failed: ${it.message}") } },
            5,
            config.twitchReconcileIntervalSeconds.coerceAtLeast(15),
            TimeUnit.SECONDS,
        )
    }

    fun stop() {
        executor.shutdownNow()
    }

    suspend fun reconcileOnce() {
        val accounts = database.creatorAccountStore.listTwitchAccounts()
        for (account in accounts) {
            reconcileAccount(account)
        }
        createDueRewards()
    }

    private suspend fun reconcileAccount(account: StoredCreatorAccount) {
        val accessToken = encryption.decrypt(account.encryptedAccessToken)
        val stream = fetchStream(accessToken, account.platformAccountId)
        if (stream == null) {
            database.liveSessionStore.recordOffline(account.id, Instant.now())
            return
        }
        database.liveSessionStore.recordLive(
            creatorAccountId = account.id,
            platformSessionId = stream.id,
            startedAt = Instant.parse(stream.startedAt),
        )
    }

    private suspend fun fetchStream(accessToken: String, userId: String): TwitchStream? {
        val response = httpClient.get("https://api.twitch.tv/helix/streams?user_id=$userId") {
            headers.append("Authorization", "Bearer $accessToken")
            headers.append("Client-Id", config.twitchClientId)
        }
        if (response.status != HttpStatusCode.OK) return null
        return json.decodeFromString<TwitchStreamsResponse>(response.bodyAsText()).data.firstOrNull()
    }

    private fun createDueRewards() {
        val sessions = database.liveSessionStore.rewardCandidates()
        val rules = database.rewardCreationStore.rules()
        val now = Instant.now()
        for (session in sessions) {
            for (rule in rules) {
                database.rewardCreationStore.createRewardAndDeliveryIfAbsent(
                    session = session,
                    rule = rule,
                    periodKey = periodKey(rule),
                    duration = session.durationUntil(now),
                )
            }
        }
    }

    private fun periodKey(rule: StoredRewardRule): String =
        when (rule.cooldownPolicy.uppercase()) {
            "SESSION_ONLY" -> "session"
            else -> DateTimeFormatter.ISO_LOCAL_DATE.format(Instant.now().atZone(zoneId).toLocalDate())
        }

    private fun RewardCandidateSession.durationUntil(now: Instant): Duration =
        Duration.between(startedAt, endedAt ?: now).coerceAtLeast(Duration.ZERO)
}

@Serializable
private data class TwitchStreamsResponse(val data: List<TwitchStream>)

@Serializable
private data class TwitchStream(
    val id: String,
    @SerialName("started_at") val startedAt: String,
)
