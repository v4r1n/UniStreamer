package com.v4r1n.unistreamer.core.service

import com.v4r1n.unistreamer.core.model.CreatorAccount
import com.v4r1n.unistreamer.core.model.CreatorPlatform
import java.util.UUID

interface CreatorAccountRepository {
    fun findByMinecraftUuidAndPlatform(minecraftUuid: UUID, platform: CreatorPlatform): CreatorAccount?
    fun findByPlatformAccountId(platform: CreatorPlatform, platformAccountId: String): CreatorAccount?
    fun save(account: CreatorAccount): CreatorAccount
}

class CreatorIdentityService(private val repository: CreatorAccountRepository) {
    fun link(account: CreatorAccount): CreatorAccount {
        require(account.platformAccountId.isNotBlank()) { "Platform account id cannot be blank" }
        require(account.platformLogin.isNotBlank()) { "Platform login cannot be blank" }

        val byPlatform = repository.findByPlatformAccountId(account.platform, account.platformAccountId)
        if (byPlatform != null && byPlatform.minecraftUuid != account.minecraftUuid) {
            error("Platform account is already linked to another Minecraft UUID")
        }

        val byUuid = repository.findByMinecraftUuidAndPlatform(account.minecraftUuid, account.platform)
        if (byUuid != null && byUuid.platformAccountId != account.platformAccountId) {
            error("Minecraft UUID is already linked to another account on ${account.platform}")
        }

        return repository.save(account)
    }
}
