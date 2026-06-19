package com.v4r1n.unistreamer.paper.config

import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.File

class ConfigManager(private val plugin: JavaPlugin) {
    lateinit var config: YamlConfiguration
        private set
    lateinit var translations: YamlConfiguration
        private set

    val prefix: String get() = translations.getString("prefix", "<dark_aqua>[UniStreamer]</dark_aqua> ")!!
    val backendBaseUrl: String get() = config.getString("backend.base-url", "http://127.0.0.1:8098")!!
    val backendServiceToken: String get() = config.getString("backend.service-token", "")!!
    val statusPollIntervalTicks: Long get() = config.getLong("status-poll-interval-ticks", 300L)
    val serverId: String get() = config.getString("server-id", "paper-survival")!!
    val allowedCommandRoots: Set<String> get() = config.getStringList("delivery.allowed-command-roots").toSet()
    val bstatsPluginId: Int get() = config.getInt("metrics.bstats-plugin-id", 0)
    val metricsEnabled: Boolean get() = config.getBoolean("metrics.enabled", false)

    fun load() {
        plugin.saveDefaultConfig()
        config = YamlConfiguration.loadConfiguration(File(plugin.dataFolder, "config.yml"))
        ConfigVersion.migrate(config)
        validate()

        val language = config.getString("language", "en_US")!!
        val translationFile = File(plugin.dataFolder, "translations/$language.yml")
        if (!translationFile.exists()) {
            translationFile.parentFile.mkdirs()
            plugin.saveResource("translations/$language.yml", false)
        }
        translations = YamlConfiguration.loadConfiguration(translationFile)
        if (translations.getInt("messages-version", 0) < 1) {
            error("translations/$language.yml has unsupported messages-version")
        }
    }

    private fun validate() {
        if (config.getInt("config-version", 0) != ConfigVersion.CURRENT) {
            error("config-version must be ${ConfigVersion.CURRENT}")
        }
        if (backendServiceToken.isBlank()) {
            error("backend.service-token is required")
        }
        if (allowedCommandRoots.isEmpty()) {
            error("delivery.allowed-command-roots must not be empty")
        }
    }
}

object ConfigVersion {
    const val CURRENT = 1

    fun migrate(config: YamlConfiguration): Boolean {
        val version = config.getInt("config-version", CURRENT)
        if (version > CURRENT) error("Config version $version is newer than this plugin supports")
        config.set("config-version", CURRENT)
        return version != CURRENT
    }
}
