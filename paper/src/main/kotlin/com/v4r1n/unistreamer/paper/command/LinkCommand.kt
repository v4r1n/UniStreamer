package com.v4r1n.unistreamer.paper.command

import com.v4r1n.unistreamer.paper.UniStreamerPlugin
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

class LinkCommand(private val plugin: UniStreamerPlugin) : SubCommand {
    override val name = "link"
    override val permission = "unistreamer.command.link"

    override fun execute(sender: CommandSender, args: List<String>, silent: Boolean) {
        val player = sender as? Player ?: run {
            plugin.messageService.send(sender, "command.player-only")
            return
        }
        if (!args.firstOrNull().equals("twitch", ignoreCase = true)) {
            plugin.messageService.send(sender, "command.link-usage")
            return
        }

        plugin.scheduler.runAsync {
            runCatching {
                plugin.backendClient.startTwitchLink(player.uniqueId)
            }.onSuccess { response ->
                plugin.scheduler.runEntity(player, {
                    plugin.messageService.send(
                        player,
                        "command.link-started",
                        "url" to response.verificationUri,
                        "code" to response.userCode,
                    )
                })
                pollUntilLinked(player, response.requestId, response.interval, response.expiresIn)
            }.onFailure {
                plugin.scheduler.runEntity(player, {
                    plugin.messageService.send(player, "command.backend-error", "error" to (it.message ?: "unknown"))
                })
            }
        }
    }

    override fun complete(sender: CommandSender, args: List<String>): List<String> =
        if (args.size <= 1) completeContains(args.firstOrNull().orEmpty(), listOf("twitch")) else emptyList()

    private fun pollUntilLinked(player: Player, requestId: String, intervalSeconds: Int, expiresIn: Long) {
        val attempts = (expiresIn / intervalSeconds.coerceAtLeast(1)).coerceAtMost(120)
        repeat(attempts.toInt()) {
            Thread.sleep(intervalSeconds.coerceAtLeast(1) * 1000L)
            val status = runCatching { plugin.backendClient.pollTwitchLink(requestId) }.getOrNull() ?: return@repeat
            if (status.status == "linked") {
                plugin.scheduler.runEntity(player, {
                    plugin.messageService.send(player, "command.link-complete", "account" to status.platformLogin.orEmpty())
                })
                return
            }
            if (status.status == "expired") {
                plugin.scheduler.runEntity(player, {
                    plugin.messageService.send(player, "command.link-expired")
                })
                return
            }
        }
    }
}
