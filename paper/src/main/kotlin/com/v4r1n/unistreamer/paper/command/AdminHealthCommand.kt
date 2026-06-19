package com.v4r1n.unistreamer.paper.command

import com.v4r1n.unistreamer.paper.UniStreamerPlugin
import org.bukkit.command.CommandSender

class AdminHealthCommand(private val plugin: UniStreamerPlugin) : SubCommand {
    override val name = "admin"
    override val permission = "unistreamer.admin"

    override fun execute(sender: CommandSender, args: List<String>, silent: Boolean) {
        if (!args.firstOrNull().equals("health", ignoreCase = true)) {
            plugin.messageService.send(sender, "command.admin-usage")
            return
        }
        plugin.scheduler.runAsync {
            runCatching { plugin.backendClient.health() }
                .onSuccess { health ->
                    plugin.scheduler.runGlobal {
                        if (!silent) plugin.messageService.send(sender, "command.admin-health", "status" to health.status)
                    }
                }
                .onFailure {
                    plugin.scheduler.runGlobal {
                        plugin.messageService.send(sender, "command.backend-error", "error" to (it.message ?: "unknown"))
                    }
                }
        }
    }

    override fun complete(sender: CommandSender, args: List<String>): List<String> =
        if (args.size <= 1) completeContains(args.firstOrNull().orEmpty(), listOf("health")) else emptyList()
}
