package com.v4r1n.unistreamer.paper.command

import org.bukkit.command.CommandSender

interface SubCommand {
    val name: String
    val permission: String?
    fun execute(sender: CommandSender, args: List<String>, silent: Boolean)
    fun complete(sender: CommandSender, args: List<String>): List<String> = emptyList()
}

data class ParsedArgs(val args: List<String>, val silent: Boolean) {
    companion object {
        private val silentFlags = setOf("-s", "--silent")

        fun of(raw: Array<out String>): ParsedArgs {
            val silent = raw.any { it.lowercase() in silentFlags }
            return ParsedArgs(raw.filterNot { it.lowercase() in silentFlags }, silent)
        }
    }
}

fun completeContains(token: String, options: Collection<String>): List<String> =
    options.filter { it.contains(token, ignoreCase = true) }.sorted()
