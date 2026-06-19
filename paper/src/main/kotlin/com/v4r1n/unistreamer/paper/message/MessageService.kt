package com.v4r1n.unistreamer.paper.message

import net.kyori.adventure.text.minimessage.MiniMessage
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder
import org.bukkit.command.CommandSender
import org.bukkit.configuration.file.YamlConfiguration

class MessageService(
    private val translations: YamlConfiguration,
    private val prefix: String,
) {
    private val miniMessage = MiniMessage.miniMessage()

    fun send(target: CommandSender, key: String, vararg placeholders: Pair<String, String>) {
        val resolvers = placeholders.map { Placeholder.unparsed(it.first, it.second) }.toTypedArray()
        val raw = translations.getString(key) ?: "<red>missing message: $key"
        target.sendMessage(miniMessage.deserialize(prefix).append(miniMessage.deserialize(raw, *resolvers)))
    }
}
