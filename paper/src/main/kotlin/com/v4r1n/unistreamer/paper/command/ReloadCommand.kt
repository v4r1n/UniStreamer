package com.v4r1n.unistreamer.paper.command

import com.v4r1n.unistreamer.paper.UniStreamerPlugin
import org.bukkit.command.CommandSender

class ReloadCommand(private val plugin: UniStreamerPlugin) : SubCommand {
    override val name = "reload"
    override val permission = "unistreamer.command.reload"

    override fun execute(sender: CommandSender, args: List<String>, silent: Boolean) {
        if (plugin.reloadRuntime()) {
            if (!silent) plugin.messageService.send(sender, "command.reload-success")
        } else {
            plugin.messageService.send(sender, "command.reload-failed")
        }
    }
}
