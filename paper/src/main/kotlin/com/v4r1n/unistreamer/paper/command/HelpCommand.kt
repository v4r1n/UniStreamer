package com.v4r1n.unistreamer.paper.command

import com.v4r1n.unistreamer.paper.message.MessageService
import org.bukkit.command.CommandSender

class HelpCommand(private val messageService: MessageService) : SubCommand {
    override val name = "help"
    override val permission: String? = null

    override fun execute(sender: CommandSender, args: List<String>, silent: Boolean) {
        if (!silent) {
            messageService.send(sender, "command.help", "commands" to "help, version, link, unlink, status, reload, admin health")
        }
    }
}
