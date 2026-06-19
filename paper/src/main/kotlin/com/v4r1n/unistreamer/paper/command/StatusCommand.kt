package com.v4r1n.unistreamer.paper.command

import com.v4r1n.unistreamer.paper.UniStreamerPlugin
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

class StatusCommand(private val plugin: UniStreamerPlugin) : SubCommand {
    override val name = "status"
    override val permission = "unistreamer.command.status"

    override fun execute(sender: CommandSender, args: List<String>, silent: Boolean) {
        if (sender is Player) {
            val live = plugin.liveStatusCache.isLive(sender.uniqueId)
            plugin.messageService.send(sender, "command.status-player", "live" to live.toString())
        } else {
            plugin.messageService.send(sender, "command.status-console")
        }
    }
}
