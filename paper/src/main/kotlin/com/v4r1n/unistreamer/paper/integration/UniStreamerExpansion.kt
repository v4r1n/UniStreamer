package com.v4r1n.unistreamer.paper.integration

import com.v4r1n.unistreamer.paper.UniStreamerPlugin
import me.clip.placeholderapi.expansion.PlaceholderExpansion
import org.bukkit.OfflinePlayer

class UniStreamerExpansion(private val plugin: UniStreamerPlugin) : PlaceholderExpansion() {
    override fun getIdentifier(): String = "unistreamer"
    override fun getAuthor(): String = "v4r1n"
    override fun getVersion(): String = plugin.pluginMeta.version
    override fun persist(): Boolean = true

    override fun onRequest(player: OfflinePlayer?, params: String): String? {
        val uuid = player?.uniqueId ?: return ""
        return when (params.lowercase()) {
            "live" -> plugin.liveStatusCache.isLive(uuid).toString()
            "live_badge" -> plugin.liveStatusCache.badge(uuid)
            else -> null
        }
    }
}
