package com.v4r1n.unistreamer.backend

import com.v4r1n.unistreamer.backend.api.configureRoutes
import com.v4r1n.unistreamer.backend.config.BackendConfig
import com.v4r1n.unistreamer.backend.storage.Database
import com.v4r1n.unistreamer.backend.storage.RewardRuleStore
import com.v4r1n.unistreamer.backend.twitch.TwitchDeviceFlowService
import com.v4r1n.unistreamer.backend.twitch.TwitchReconcileService
import com.v4r1n.unistreamer.backend.util.TokenEncryptionService
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import kotlinx.serialization.json.Json

fun main() {
    val config = BackendConfig.fromEnv()
    val database = Database.connect(config)
    database.migrate()

    RewardRuleStore(database.jdbi).syncBundledRules()

    val encryption = TokenEncryptionService(config.tokenKeyBase64)
    val twitchDeviceFlowService = TwitchDeviceFlowService(
        config = config,
        creatorAccountStore = database.creatorAccountStore,
        encryption = encryption,
    )
    val twitchReconcileService = TwitchReconcileService(
        config = config,
        database = database,
        encryption = encryption,
    ).also { it.start() }
    Runtime.getRuntime().addShutdownHook(Thread {
        twitchReconcileService.stop()
        database.close()
    })

    embeddedServer(Netty, host = config.host, port = config.port) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                prettyPrint = false
            })
        }
        configureRoutes(
            config = config,
            database = database,
            twitchDeviceFlowService = twitchDeviceFlowService,
        )
    }.start(wait = true)
}
