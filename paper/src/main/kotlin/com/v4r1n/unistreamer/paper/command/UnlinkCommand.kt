package com.v4r1n.unistreamer.paper.command

import com.v4r1n.unistreamer.paper.UniStreamerPlugin
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

class UnlinkCommand(private val plugin: UniStreamerPlugin) : SubCommand {
    override val name = "unlink"
    override val permission = "unistreamer.command.unlink"

    override fun execute(sender: CommandSender, args: List<String>, silent: Boolean) {
        val player = sender as? Player ?: run {
            plugin.messageService.send(sender, "command.player-only")
            return
        }
        if (!args.firstOrNull().equals("twitch", ignoreCase = true)) {
            plugin.messageService.send(sender, "command.unlink-usage")
            return
        }
        plugin.scheduler.runAsync {
            val unlinked = runCatching { plugin.backendClient.unlinkTwitch(player.uniqueId) }.getOrDefault(false)
            plugin.scheduler.runEntity(player, {
                if (!silent) {
                    plugin.messageService.send(player, if (unlinked) "command.unlink-complete" else "command.unlink-none")
                }
            })
        }
    }

    override fun complete(sender: CommandSender, args: List<String>): List<String> =
        if (args.size <= 1) completeContains(args.firstOrNull().orEmpty(), listOf("twitch")) else emptyList()
}
