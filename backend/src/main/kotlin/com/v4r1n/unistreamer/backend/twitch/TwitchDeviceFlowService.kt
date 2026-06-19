package com.v4r1n.unistreamer.backend.twitch

import com.v4r1n.unistreamer.backend.api.DeviceLinkStartResponse
import com.v4r1n.unistreamer.backend.api.DeviceLinkStatusResponse
import com.v4r1n.unistreamer.backend.config.BackendConfig
import com.v4r1n.unistreamer.backend.storage.CreatorAccountStore
import com.v4r1n.unistreamer.backend.util.TokenEncryptionService
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class TwitchDeviceFlowService(
    private val config: BackendConfig,
    private val creatorAccountStore: CreatorAccountStore,
    private val encryption: TokenEncryptionService,
    private val httpClient: HttpClient = HttpClient(CIO),
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val pending = ConcurrentHashMap<String, PendingLink>()
    private val scopes = listOf("user:read:email")

    suspend fun start(minecraftUuid: UUID): DeviceLinkStartResponse {
        val response = httpClient.submitForm(
            url = "https://id.twitch.tv/oauth2/device",
            formParameters = Parameters.build {
                append("client_id", config.twitchClientId)
                append("scopes", scopes.joinToString(" "))
            },
        )
        val body = response.bodyAsText()
        if (response.status != HttpStatusCode.OK) {
            error("Twitch device authorization failed: ${response.status.value}")
        }
        val auth = json.decodeFromString<TwitchDeviceAuthorization>(body)
        val requestId = UUID.randomUUID().toString()
        pending[requestId] = PendingLink(
            requestId = requestId,
            minecraftUuid = minecraftUuid,
            deviceCode = auth.deviceCode,
            expiresAt = Instant.now().plusSeconds(auth.expiresIn),
        )
        return DeviceLinkStartResponse(
            requestId = requestId,
            userCode = auth.userCode,
            verificationUri = auth.verificationUri,
            expiresIn = auth.expiresIn,
            interval = auth.interval,
        )
    }

    suspend fun poll(requestId: String): DeviceLinkStatusResponse {
        val link = pending[requestId]
            ?: return DeviceLinkStatusResponse(requestId = requestId, status = "not_found", error = "unknown_request")
        if (Instant.now().isAfter(link.expiresAt)) {
            pending.remove(requestId)
            return DeviceLinkStatusResponse(requestId = requestId, status = "expired", error = "expired")
        }

        val tokenResponse = httpClient.submitForm(
            url = "https://id.twitch.tv/oauth2/token",
            formParameters = Parameters.build {
                append("client_id", config.twitchClientId)
                append("scope", scopes.joinToString(" "))
                append("device_code", link.deviceCode)
                append("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
            },
        )
        val tokenBody = tokenResponse.bodyAsText()
        if (tokenResponse.status != HttpStatusCode.OK) {
            val error = runCatching { json.decodeFromString<TwitchError>(tokenBody).message }.getOrDefault("pending")
            return DeviceLinkStatusResponse(requestId = requestId, status = "pending", error = error)
        }

        val token = json.decodeFromString<TwitchToken>(tokenBody)
        val user = fetchUser(token.accessToken)
        creatorAccountStore.upsertTwitchAccount(
            minecraftUuid = link.minecraftUuid,
            platformAccountId = user.id,
            platformLogin = user.login,
            displayName = user.displayName,
            encryptedAccessToken = encryption.encrypt(token.accessToken),
            encryptedRefreshToken = encryption.encrypt(token.refreshToken),
            tokenExpiresAt = Instant.now().plusSeconds(token.expiresIn),
        )
        pending.remove(requestId)

        return DeviceLinkStatusResponse(
            requestId = requestId,
            status = "linked",
            platformAccountId = user.id,
            platformLogin = user.login,
        )
    }

    private suspend fun fetchUser(accessToken: String): TwitchUser {
        val response = httpClient.get("https://api.twitch.tv/helix/users") {
            headers.append("Authorization", "Bearer $accessToken")
            headers.append("Client-Id", config.twitchClientId)
        }
        val body = response.bodyAsText()
        if (response.status != HttpStatusCode.OK) error("Unable to fetch Twitch user")
        return json.decodeFromString<TwitchUsersResponse>(body).data.firstOrNull()
            ?: error("Twitch user response was empty")
    }
}

private data class PendingLink(
    val requestId: String,
    val minecraftUuid: UUID,
    val deviceCode: String,
    val expiresAt: Instant,
)

@Serializable
private data class TwitchDeviceAuthorization(
    @SerialName("device_code") val deviceCode: String,
    @SerialName("expires_in") val expiresIn: Long,
    val interval: Int,
    @SerialName("user_code") val userCode: String,
    @SerialName("verification_uri") val verificationUri: String,
)

@Serializable
private data class TwitchToken(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_in") val expiresIn: Long,
)

@Serializable
private data class TwitchUsersResponse(val data: List<TwitchUser>)

@Serializable
private data class TwitchUser(
    val id: String,
    val login: String,
    @SerialName("display_name") val displayName: String,
)

@Serializable
private data class TwitchError(
    val status: Int? = null,
    val message: String? = null,
)
