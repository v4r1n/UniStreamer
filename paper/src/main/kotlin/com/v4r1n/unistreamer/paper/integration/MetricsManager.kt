package com.v4r1n.unistreamer.paper.integration

import com.v4r1n.unistreamer.paper.UniStreamerPlugin
import com.v4r1n.unistreamer.paper.config.ConfigManager
import org.bstats.bukkit.Metrics

class MetricsManager(
    private val plugin: UniStreamerPlugin,
    private val configManager: ConfigManager,
) {
    fun start() {
        if (!configManager.metricsEnabled) return
        if (configManager.bstatsPluginId <= 0) {
            plugin.logger.warning("metrics.enabled is true but metrics.bstats-plugin-id is not configured")
            return
        }
        Metrics(plugin, configManager.bstatsPluginId)
    }
}
