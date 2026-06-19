package com.v4r1n.unistreamer.paper.listener

import com.v4r1n.unistreamer.paper.reward.RewardDeliveryService
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent

class PlayerJoinListener(private val rewardDeliveryService: RewardDeliveryService) : Listener {
    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        rewardDeliveryService.claimAndDeliver(event.player)
    }
}
