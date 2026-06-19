package com.v4r1n.unistreamer.backend.api

import com.v4r1n.unistreamer.backend.config.BackendConfig
import com.v4r1n.unistreamer.backend.storage.Database
import com.v4r1n.unistreamer.backend.twitch.TwitchDeviceFlowService
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import java.util.UUID

fun Application.configureRoutes(
    config: BackendConfig,
    database: Database,
    twitchDeviceFlowService: TwitchDeviceFlowService,
) {
    routing {
        get("/health") {
            call.respond(HealthResponse(status = "ok", service = "UniStreamerBackend", version = "0.1.0"))
        }

        route("/api/v1") {
            post("/link/twitch/device") {
                if (!call.authorized(config)) return@post
                val request = call.receive<DeviceLinkStartRequest>()
                val uuid = request.minecraftUuid.parseUuidOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, ErrorResponse("invalid_minecraft_uuid"))
                call.respond(twitchDeviceFlowService.start(uuid))
            }

            get("/link/twitch/device/{requestId}") {
                if (!call.authorized(config)) return@get
                val requestId = call.parameters["requestId"].orEmpty()
                call.respond(twitchDeviceFlowService.poll(requestId))
            }

            post("/link/twitch/unlink") {
                if (!call.authorized(config)) return@post
                val request = call.receive<TwitchUnlinkRequest>()
                val uuid = request.minecraftUuid.parseUuidOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, ErrorResponse("invalid_minecraft_uuid"))
                call.respond(TwitchUnlinkResponse(database.creatorAccountStore.unlinkTwitch(uuid)))
            }

            get("/creators/status") {
                if (!call.authorized(config)) return@get
                val uuids = call.request.queryParameters["uuids"]
                    ?.split(',')
                    ?.mapNotNull { it.parseUuidOrNull() }
                    ?: emptyList()
                call.respond(CreatorStatusResponse(database.liveStatusStore.findStatuses(uuids)))
            }

            post("/reward-deliveries/claim") {
                if (!call.authorized(config)) return@post
                val request = call.receive<ClaimDeliveryRequest>()
                val uuid = request.minecraftUuid.parseUuidOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, ErrorResponse("invalid_minecraft_uuid"))
                val deliveries = database.rewardDeliveryStore.claim(uuid, request.serverId, request.limit)
                call.respond(ClaimDeliveryResponse(deliveries))
            }

            post("/reward-deliveries/{deliveryId}/complete") {
                if (!call.authorized(config)) return@post
                val deliveryId = call.parameters["deliveryId"]?.toLongOrNull()
                    ?: return@post call.respond(HttpStatusCode.BadRequest, ErrorResponse("invalid_delivery_id"))
                val request = call.receive<CompleteDeliveryRequest>()
                database.rewardDeliveryStore.complete(deliveryId, request.success, request.message)
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}

private suspend fun ApplicationCall.authorized(config: BackendConfig): Boolean {
    val header = request.headers["Authorization"].orEmpty()
    val expected = "Bearer ${config.serviceToken}"
    if (header != expected) {
        respond(HttpStatusCode.Unauthorized, ErrorResponse("unauthorized"))
        return false
    }
    return true
}

private fun String.parseUuidOrNull(): UUID? = runCatching { UUID.fromString(trim()) }.getOrNull()
