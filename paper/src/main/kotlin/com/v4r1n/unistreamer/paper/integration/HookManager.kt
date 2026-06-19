package com.v4r1n.unistreamer.paper.integration

import org.bukkit.Bukkit

class HookManager {
    val placeholderApi: Boolean by lazy { isPresent("PlaceholderAPI") }

    private fun isPresent(name: String): Boolean =
        runCatching { Bukkit.getPluginManager().getPlugin(name)?.isEnabled == true }.getOrDefault(false)
}
