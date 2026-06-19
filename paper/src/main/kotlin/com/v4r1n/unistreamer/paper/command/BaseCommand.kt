package com.v4r1n.unistreamer.paper.command

import com.v4r1n.unistreamer.paper.message.MessageService
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter

class BaseCommand(
    private val messageService: MessageService,
    private val subCommands: List<SubCommand>,
) : CommandExecutor, TabCompleter {
    override fun onCommand(sender: CommandSender, command: Command, label: String, rawArgs: Array<out String>): Boolean {
        val parsed = ParsedArgs.of(rawArgs)
        val sub = parsed.args.firstOrNull()?.let { name -> subCommands.find { it.name.equals(name, true) } }
        if (sub == null) {
            showHelp(sender)
            return true
        }
        if (sub.permission != null && !sender.hasPermission(sub.permission!!)) {
            messageService.send(sender, "command.no-permission")
            return true
        }
        sub.execute(sender, parsed.args.drop(1), parsed.silent)
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, rawArgs: Array<out String>): List<String> {
        val parsed = ParsedArgs.of(rawArgs)
        if (parsed.args.size <= 1) {
            val visible = subCommands.filter { it.permission == null || sender.hasPermission(it.permission!!) }
            return completeContains(parsed.args.firstOrNull().orEmpty(), visible.map { it.name })
        }
        val sub = subCommands.find { it.name.equals(parsed.args.first(), true) } ?: return emptyList()
        return (sub.complete(sender, parsed.args.drop(1)) + completeContains(parsed.args.lastOrNull().orEmpty(), listOf("-s", "--silent"))).sorted()
    }

    private fun showHelp(sender: CommandSender) {
        val visible = subCommands
            .filter { it.permission == null || sender.hasPermission(it.permission!!) }
            .joinToString(", ") { it.name }
        messageService.send(sender, "command.help", "commands" to visible)
    }
}
