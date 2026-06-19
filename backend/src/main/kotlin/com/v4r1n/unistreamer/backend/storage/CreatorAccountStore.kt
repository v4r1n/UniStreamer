package com.v4r1n.unistreamer.backend.storage

import java.time.Instant
import java.util.UUID
import org.jdbi.v3.core.Jdbi

data class StoredCreatorAccount(
    val id: Long,
    val minecraftUuid: UUID,
    val platformAccountId: String,
    val platformLogin: String,
    val displayName: String,
    val encryptedAccessToken: String,
    val encryptedRefreshToken: String,
)

class CreatorAccountStore(private val jdbi: Jdbi) {
    fun upsertTwitchAccount(
        minecraftUuid: UUID,
        platformAccountId: String,
        platformLogin: String,
        displayName: String,
        encryptedAccessToken: String,
        encryptedRefreshToken: String,
        tokenExpiresAt: Instant,
    ): StoredCreatorAccount = jdbi.withHandle<StoredCreatorAccount, Exception> { handle ->
        handle.createUpdate(
            """
            INSERT INTO creator_account (
                minecraft_uuid, platform, platform_account_id, platform_login, display_name,
                access_token_cipher, refresh_token_cipher, token_expires_at
            ) VALUES (
                :minecraft_uuid, 'TWITCH', :platform_account_id, :platform_login, :display_name,
                :access_token_cipher, :refresh_token_cipher, :token_expires_at
            )
            ON DUPLICATE KEY UPDATE
                minecraft_uuid = VALUES(minecraft_uuid),
                platform_login = VALUES(platform_login),
                display_name = VALUES(display_name),
                access_token_cipher = VALUES(access_token_cipher),
                refresh_token_cipher = VALUES(refresh_token_cipher),
                token_expires_at = VALUES(token_expires_at)
            """.trimIndent(),
        )
            .bind("minecraft_uuid", minecraftUuid.toString())
            .bind("platform_account_id", platformAccountId)
            .bind("platform_login", platformLogin)
            .bind("display_name", displayName)
            .bind("access_token_cipher", encryptedAccessToken)
            .bind("refresh_token_cipher", encryptedRefreshToken)
            .bind("token_expires_at", tokenExpiresAt)
            .execute()

        findByPlatformAccountId(platformAccountId)
            ?: error("Failed to load stored Twitch account after upsert")
    }

    fun findByPlatformAccountId(platformAccountId: String): StoredCreatorAccount? =
        jdbi.withHandle<StoredCreatorAccount?, Exception> { handle ->
            handle.createQuery(
                """
                SELECT id, minecraft_uuid, platform_account_id, platform_login, display_name,
                       access_token_cipher, refresh_token_cipher
                FROM creator_account
                WHERE platform = 'TWITCH' AND platform_account_id = :platform_account_id
                """.trimIndent(),
            )
                .bind("platform_account_id", platformAccountId)
                .map { rs, _ ->
                    StoredCreatorAccount(
                        id = rs.getLong("id"),
                        minecraftUuid = UUID.fromString(rs.getString("minecraft_uuid")),
                        platformAccountId = rs.getString("platform_account_id"),
                        platformLogin = rs.getString("platform_login"),
                        displayName = rs.getString("display_name"),
                        encryptedAccessToken = rs.getString("access_token_cipher"),
                        encryptedRefreshToken = rs.getString("refresh_token_cipher"),
                    )
                }
                .findOne()
                .orElse(null)
        }

    fun unlinkTwitch(minecraftUuid: UUID): Boolean =
        jdbi.withHandle<Boolean, Exception> { handle ->
            handle.createUpdate(
                """
                DELETE FROM creator_account
                WHERE platform = 'TWITCH' AND minecraft_uuid = :minecraft_uuid
                """.trimIndent(),
            )
                .bind("minecraft_uuid", minecraftUuid.toString())
                .execute() > 0
        }

    fun listTwitchAccounts(): List<StoredCreatorAccount> =
        jdbi.withHandle<List<StoredCreatorAccount>, Exception> { handle ->
            handle.createQuery(
                """
                SELECT id, minecraft_uuid, platform_account_id, platform_login, display_name,
                       access_token_cipher, refresh_token_cipher
                FROM creator_account
                WHERE platform = 'TWITCH'
                """.trimIndent(),
            )
                .map { rs, _ ->
                    StoredCreatorAccount(
                        id = rs.getLong("id"),
                        minecraftUuid = UUID.fromString(rs.getString("minecraft_uuid")),
                        platformAccountId = rs.getString("platform_account_id"),
                        platformLogin = rs.getString("platform_login"),
                        displayName = rs.getString("display_name"),
                        encryptedAccessToken = rs.getString("access_token_cipher"),
                        encryptedRefreshToken = rs.getString("refresh_token_cipher"),
                    )
                }
                .list()
        }
}
