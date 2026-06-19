package com.v4r1n.unistreamer.paper.backend

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.UUID

class BackendClient(
    private val baseUrl: String,
    private val serviceToken: String,
    private val httpClient: HttpClient = HttpClient.newHttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun health(): HealthResponse =
        get("/health", authorized = false)

    fun startTwitchLink(uuid: UUID): DeviceLinkStartResponse =
        post("/api/v1/link/twitch/device", DeviceLinkStartRequest(uuid.toString()))

    fun pollTwitchLink(requestId: String): DeviceLinkStatusResponse =
        get("/api/v1/link/twitch/device/$requestId")

    fun unlinkTwitch(uuid: UUID): Boolean =
        post<TwitchUnlinkRequest, TwitchUnlinkResponse>(
            "/api/v1/link/twitch/unlink",
            TwitchUnlinkRequest(uuid.toString()),
        ).unlinked

    fun fetchStatuses(uuids: Collection<UUID>): List<CreatorStatusDto> {
        if (uuids.isEmpty()) return emptyList()
        val query = uuids.joinToString(",")
        return get<CreatorStatusResponse>("/api/v1/creators/status?uuids=$query").creators
    }

    fun claimDeliveries(uuid: UUID, serverId: String): List<ClaimedDeliveryDto> =
        post<ClaimDeliveryRequest, ClaimDeliveryResponse>(
            "/api/v1/reward-deliveries/claim",
            ClaimDeliveryRequest(uuid.toString(), serverId),
        ).deliveries

    fun completeDelivery(deliveryId: Long, success: Boolean, message: String?) {
        postNoBody("/api/v1/reward-deliveries/$deliveryId/complete", CompleteDeliveryRequest(success, message))
    }

    private inline fun <reified T> get(path: String, authorized: Boolean = true): T {
        val builder = HttpRequest.newBuilder(uri(path)).GET()
        if (authorized) builder.header("Authorization", "Bearer $serviceToken")
        val response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString())
        check(response.statusCode() in 200..299) { "Backend GET $path failed with ${response.statusCode()}" }
        return json.decodeFromString(response.body())
    }

    private inline fun <reified I, reified O> post(path: String, input: I): O {
        val request = json.encodeToString(input)
        val response = httpClient.send(
            HttpRequest.newBuilder(uri(path))
                .header("Authorization", "Bearer $serviceToken")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(request))
                .build(),
            HttpResponse.BodyHandlers.ofString(),
        )
        check(response.statusCode() in 200..299) { "Backend POST $path failed with ${response.statusCode()}" }
        return json.decodeFromString(response.body())
    }

    private inline fun <reified I> postNoBody(path: String, input: I) {
        val request = json.encodeToString(input)
        val response = httpClient.send(
            HttpRequest.newBuilder(uri(path))
                .header("Authorization", "Bearer $serviceToken")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(request))
                .build(),
            HttpResponse.BodyHandlers.ofString(),
        )
        check(response.statusCode() in 200..299) { "Backend POST $path failed with ${response.statusCode()}" }
    }

    private fun uri(path: String): URI = URI.create(baseUrl.trimEnd('/') + path)
}
