package com.v4r1n.unistreamer.paper.reward

import com.v4r1n.unistreamer.core.service.CommandWhitelist
import com.v4r1n.unistreamer.paper.UniStreamerPlugin
import com.v4r1n.unistreamer.paper.backend.BackendClient
import com.v4r1n.unistreamer.paper.backend.ClaimedDeliveryDto
import com.v4r1n.unistreamer.paper.config.ConfigManager
import com.v4r1n.unistreamer.paper.scheduler.SchedulerAdapter
import org.bukkit.Bukkit
import org.bukkit.entity.Player

class RewardDeliveryService(
    private val plugin: UniStreamerPlugin,
    private val scheduler: SchedulerAdapter,
    private val backendClient: BackendClient,
    private val configManager: ConfigManager,
) {
    private val whitelist = CommandWhitelist(configManager.allowedCommandRoots)

    fun claimAndDeliver(player: Player) {
        scheduler.runAsync {
            runCatching {
                backendClient.claimDeliveries(player.uniqueId, configManager.serverId)
            }.onSuccess { deliveries ->
                deliveries.forEach { delivery -> deliver(player, delivery) }
            }.onFailure {
                plugin.logger.warning("Unable to claim UniStreamer rewards for ${player.name}: ${it.message}")
            }
        }
    }

    private fun deliver(player: Player, delivery: ClaimedDeliveryDto) {
        scheduler.runEntity(player, {
            val command = delivery.command
                .replace("{player}", player.name)
                .replace("{uuid}", player.uniqueId.toString())
            if (!whitelist.isAllowed(command)) {
                complete(delivery.deliveryId, false, "command_not_whitelisted")
                return@runEntity
            }
            val success = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.removePrefix("/"))
            complete(delivery.deliveryId, success, if (success) null else "dispatch_failed")
        }, retired = {
            complete(delivery.deliveryId, false, "player_unavailable")
        })
    }

    private fun complete(deliveryId: Long, success: Boolean, message: String?) {
        scheduler.runAsync {
            runCatching {
                backendClient.completeDelivery(deliveryId, success, message)
            }.onFailure {
                plugin.logger.warning("Unable to complete UniStreamer delivery $deliveryId: ${it.message}")
            }
        }
    }
}
