package com.v4r1n.unistreamer.paper

import com.v4r1n.unistreamer.paper.backend.BackendClient
import com.v4r1n.unistreamer.paper.command.AdminHealthCommand
import com.v4r1n.unistreamer.paper.command.BaseCommand
import com.v4r1n.unistreamer.paper.command.HelpCommand
import com.v4r1n.unistreamer.paper.command.LinkCommand
import com.v4r1n.unistreamer.paper.command.ReloadCommand
import com.v4r1n.unistreamer.paper.command.StatusCommand
import com.v4r1n.unistreamer.paper.command.UnlinkCommand
import com.v4r1n.unistreamer.paper.command.VersionCommand
import com.v4r1n.unistreamer.paper.config.ConfigManager
import com.v4r1n.unistreamer.paper.integration.HookManager
import com.v4r1n.unistreamer.paper.integration.MetricsManager
import com.v4r1n.unistreamer.paper.integration.UniStreamerExpansion
import com.v4r1n.unistreamer.paper.listener.PlayerJoinListener
import com.v4r1n.unistreamer.paper.message.MessageService
import com.v4r1n.unistreamer.paper.reward.RewardDeliveryService
import com.v4r1n.unistreamer.paper.scheduler.SchedulerAdapter
import com.v4r1n.unistreamer.paper.status.LiveStatusCache
import org.bukkit.plugin.java.JavaPlugin

class UniStreamerPlugin : JavaPlugin() {
    lateinit var scheduler: SchedulerAdapter
        private set
    lateinit var configManager: ConfigManager
        private set
    lateinit var messageService: MessageService
        private set
    lateinit var backendClient: BackendClient
        private set
    lateinit var liveStatusCache: LiveStatusCache
        private set
    lateinit var rewardDeliveryService: RewardDeliveryService
        private set

    private var expansion: UniStreamerExpansion? = null

    override fun onEnable() {
        scheduler = SchedulerAdapter(this)
        if (!loadServices()) {
            server.pluginManager.disablePlugin(this)
            return
        }

        val command = BaseCommand(
            messageService = messageService,
            subCommands = listOf(
                HelpCommand(messageService),
                VersionCommand(this, messageService),
                ReloadCommand(this),
                LinkCommand(this),
                UnlinkCommand(this),
                StatusCommand(this),
                AdminHealthCommand(this),
            ),
        )
        getCommand("unistreamer")?.setExecutor(command)
        getCommand("unistreamer")?.tabCompleter = command

        server.pluginManager.registerEvents(PlayerJoinListener(rewardDeliveryService), this)

        val hooks = HookManager()
        if (hooks.placeholderApi) {
            expansion = UniStreamerExpansion(this).also { it.register() }
        }

        MetricsManager(this, configManager).start()
        liveStatusCache.start()
    }

    override fun onDisable() {
        expansion?.unregister()
        liveStatusCache.stop()
    }

    fun reloadRuntime(): Boolean {
        liveStatusCache.stop()
        return loadServices().also {
            if (it) liveStatusCache.start()
        }
    }

    private fun loadServices(): Boolean = runCatching {
        configManager = ConfigManager(this).also { it.load() }
        messageService = MessageService(configManager.translations, configManager.prefix)
        backendClient = BackendClient(configManager.backendBaseUrl, configManager.backendServiceToken)
        liveStatusCache = LiveStatusCache(this, scheduler, backendClient, configManager.statusPollIntervalTicks)
        rewardDeliveryService = RewardDeliveryService(this, scheduler, backendClient, configManager)
    }.onFailure {
        logger.severe("Failed to enable UniStreamer: ${it.message}")
    }.isSuccess
}
