package com.v4r1n.unistreamer.backend.storage

import com.v4r1n.unistreamer.backend.config.BackendConfig
import com.v4r1n.unistreamer.backend.config.StorageBackend
import java.util.Base64
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.jdbi.v3.core.statement.UnableToExecuteStatementException
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.testcontainers.DockerClientFactory
import org.testcontainers.containers.MariaDBContainer

class MariaDbIntegrationTest {
    @Test
    fun `migrations create unique constraints and delivery claim works on MariaDB`() {
        assumeTrue(runCatching { DockerClientFactory.instance().isDockerAvailable }.getOrDefault(false))

        MariaDBContainer("mariadb:11.4").use { container ->
            container.start()
            val database = Database.connect(
                BackendConfig(
                    host = "127.0.0.1",
                    port = 0,
                    serviceToken = "test-token",
                    tokenKeyBase64 = Base64.getEncoder().encodeToString(ByteArray(32) { 1 }),
                    twitchClientId = "test-client",
                    storageBackend = StorageBackend.MARIADB,
                    networkMode = true,
                    jdbcUrl = container.jdbcUrl,
                    jdbcUser = container.username,
                    jdbcPassword = container.password,
                    twitchReconcileIntervalSeconds = 60L,
                ),
            )
            database.use {
                it.migrate()
                val uuid = UUID.randomUUID()
                seedDelivery(it, uuid)

                val firstClaim = it.rewardDeliveryStore.claim(uuid, "paper-1", 10)
                val secondClaim = it.rewardDeliveryStore.claim(uuid, "paper-2", 10)

                assertEquals(1, firstClaim.size)
                assertEquals(0, secondClaim.size)
                it.rewardDeliveryStore.complete(firstClaim.single().deliveryId, success = true, message = null)

                assertFailsWith<UnableToExecuteStatementException> {
                    insertDuplicatePlatformAccount(it, uuid)
                }
            }
        }
    }

    private fun seedDelivery(database: Database, uuid: UUID) {
        database.jdbi.useHandle<Exception> { handle ->
            handle.createUpdate(
                """
                INSERT INTO creator_account (
                    minecraft_uuid, platform, platform_account_id, platform_login, display_name,
                    access_token_cipher, refresh_token_cipher
                ) VALUES (:uuid, 'TWITCH', 'platform-1', 'creator', 'Creator', 'a', 'b')
                """.trimIndent(),
            ).bind("uuid", uuid.toString()).execute()

            val accountId = handle.createQuery("SELECT id FROM creator_account WHERE platform_account_id = 'platform-1'")
                .mapTo(Long::class.java)
                .one()
            handle.createUpdate(
                """
                INSERT INTO live_session (creator_account_id, platform, platform_session_id, started_at, status)
                VALUES (:account_id, 'TWITCH', 'session-1', CURRENT_TIMESTAMP, 'LIVE')
                """.trimIndent(),
            ).bind("account_id", accountId).execute()
            handle.createUpdate(
                """
                INSERT INTO reward_rule (rule_key, platform, command_template)
                VALUES ('two-hours', 'TWITCH', 'give {player} diamond 1')
                """.trimIndent(),
            ).execute()
            val sessionId = handle.createQuery("SELECT id FROM live_session WHERE platform_session_id = 'session-1'")
                .mapTo(Long::class.java)
                .one()
            val ruleId = handle.createQuery("SELECT id FROM reward_rule WHERE rule_key = 'two-hours'")
                .mapTo(Long::class.java)
                .one()
            handle.createUpdate(
                """
                INSERT INTO creator_reward (creator_account_id, live_session_id, reward_rule_id, status, period_key)
                VALUES (:account_id, :session_id, :rule_id, 'APPROVED', '2026-06-19')
                """.trimIndent(),
            )
                .bind("account_id", accountId)
                .bind("session_id", sessionId)
                .bind("rule_id", ruleId)
                .execute()
            val rewardId = handle.createQuery("SELECT id FROM creator_reward WHERE live_session_id = :session_id")
                .bind("session_id", sessionId)
                .mapTo(Long::class.java)
                .one()
            handle.createUpdate(
                """
                INSERT INTO reward_delivery (creator_reward_id, minecraft_uuid, status, command_template)
                VALUES (:reward_id, :uuid, 'PENDING', 'give {player} diamond 1')
                """.trimIndent(),
            )
                .bind("reward_id", rewardId)
                .bind("uuid", uuid.toString())
                .execute()
        }
    }

    private fun insertDuplicatePlatformAccount(database: Database, uuid: UUID) {
        database.jdbi.useHandle<Exception> { handle ->
            handle.createUpdate(
                """
                INSERT INTO creator_account (
                    minecraft_uuid, platform, platform_account_id, platform_login, display_name,
                    access_token_cipher, refresh_token_cipher
                ) VALUES (:uuid, 'TWITCH', 'platform-1', 'other', 'Other', 'a', 'b')
                """.trimIndent(),
            ).bind("uuid", uuid.toString()).execute()
        }
    }

    private inline fun Database.use(block: (Database) -> Unit) {
        try {
            block(this)
        } finally {
            close()
        }
    }
}
