package com.v4r1n.unistreamer.paper.command

import com.v4r1n.unistreamer.paper.UniStreamerPlugin
import com.v4r1n.unistreamer.paper.message.MessageService
import org.bukkit.command.CommandSender

class VersionCommand(
    private val plugin: UniStreamerPlugin,
    private val messageService: MessageService,
) : SubCommand {
    override val name = "version"
    override val permission = "unistreamer.command.version"

    override fun execute(sender: CommandSender, args: List<String>, silent: Boolean) {
        if (!silent) {
            messageService.send(sender, "command.version", "version" to plugin.pluginMeta.version)
        }
    }
}
