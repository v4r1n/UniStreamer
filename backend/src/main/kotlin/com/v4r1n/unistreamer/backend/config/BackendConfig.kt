package com.v4r1n.unistreamer.backend.config

enum class StorageBackend {
    MARIADB,
    MYSQL,
    H2,
    SQLITE,
}

data class BackendConfig(
    val host: String,
    val port: Int,
    val serviceToken: String,
    val tokenKeyBase64: String,
    val twitchClientId: String,
    val storageBackend: StorageBackend,
    val networkMode: Boolean,
    val jdbcUrl: String,
    val jdbcUser: String,
    val jdbcPassword: String,
    val twitchReconcileIntervalSeconds: Long,
) {
    init {
        require(serviceToken.isNotBlank()) { "UNISTREAMER_SERVICE_TOKEN is required" }
        require(tokenKeyBase64.isNotBlank()) { "UNISTREAMER_TOKEN_KEY is required" }
        require(twitchClientId.isNotBlank()) { "TWITCH_CLIENT_ID is required" }
        if (networkMode && storageBackend !in setOf(StorageBackend.MARIADB, StorageBackend.MYSQL)) {
            error("Network mode requires MariaDB/MySQL storage; ${storageBackend.name} is dev-only")
        }
    }

    companion object {
        fun fromEnv(env: Map<String, String> = System.getenv()): BackendConfig {
            val backend = env["UNISTREAMER_STORAGE_BACKEND"]
                ?.uppercase()
                ?.let(StorageBackend::valueOf)
                ?: StorageBackend.MARIADB
            val networkMode = env["UNISTREAMER_NETWORK_MODE"]?.toBooleanStrictOrNull() ?: true
            val defaultUrl = when (backend) {
                StorageBackend.H2 -> "jdbc:h2:mem:unistreamer;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
                StorageBackend.SQLITE -> "jdbc:sqlite:unistreamer-dev.db"
                StorageBackend.MARIADB -> ""
                StorageBackend.MYSQL -> ""
            }

            return BackendConfig(
                host = env["UNISTREAMER_HOST"] ?: "127.0.0.1",
                port = env["UNISTREAMER_PORT"]?.toIntOrNull() ?: 8098,
                serviceToken = env["UNISTREAMER_SERVICE_TOKEN"].orEmpty(),
                tokenKeyBase64 = env["UNISTREAMER_TOKEN_KEY"].orEmpty(),
                twitchClientId = env["TWITCH_CLIENT_ID"].orEmpty(),
                storageBackend = backend,
                networkMode = networkMode,
                jdbcUrl = env["UNISTREAMER_DB_URL"] ?: defaultUrl,
                jdbcUser = env["UNISTREAMER_DB_USER"].orEmpty(),
                jdbcPassword = env["UNISTREAMER_DB_PASSWORD"].orEmpty(),
                twitchReconcileIntervalSeconds = env["UNISTREAMER_TWITCH_RECONCILE_INTERVAL_SECONDS"]?.toLongOrNull() ?: 60L,
            )
        }
    }
}
