package com.v4r1n.unistreamer.backend.storage

import com.v4r1n.unistreamer.backend.config.BackendConfig
import com.v4r1n.unistreamer.backend.config.StorageBackend
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import org.jdbi.v3.core.Jdbi
import org.jdbi.v3.core.kotlin.KotlinPlugin

class Database private constructor(
    private val dataSource: HikariDataSource,
    val jdbi: Jdbi,
) {
    val creatorAccountStore = CreatorAccountStore(jdbi)
    val liveStatusStore = LiveStatusStore(jdbi)
    val liveSessionStore = LiveSessionStore(jdbi)
    val rewardCreationStore = RewardCreationStore(jdbi)
    val rewardDeliveryStore = RewardDeliveryStore(jdbi)

    fun migrate() {
        Flyway.configure()
            .dataSource(dataSource)
            .locations("classpath:db/migration")
            .load()
            .migrate()
    }

    fun close() {
        dataSource.close()
    }

    companion object {
        fun connect(config: BackendConfig): Database {
            require(config.jdbcUrl.isNotBlank()) { "UNISTREAMER_DB_URL is required for ${config.storageBackend}" }

            val hikari = HikariConfig().apply {
                jdbcUrl = config.jdbcUrl
                username = config.jdbcUser
                password = config.jdbcPassword
                maximumPoolSize = 10
                poolName = "UniStreamer-DB"
                driverClassName = when (config.storageBackend) {
                    StorageBackend.MARIADB, StorageBackend.MYSQL -> "org.mariadb.jdbc.Driver"
                    StorageBackend.H2 -> "org.h2.Driver"
                    StorageBackend.SQLITE -> "org.sqlite.JDBC"
                }
            }
            val dataSource = HikariDataSource(hikari)
            val jdbi = Jdbi.create(dataSource).installPlugin(KotlinPlugin())
            return Database(dataSource, jdbi)
        }
    }
}
