package com.v4r1n.unistreamer.paper.status

import com.v4r1n.unistreamer.paper.UniStreamerPlugin
import com.v4r1n.unistreamer.paper.backend.BackendClient
import com.v4r1n.unistreamer.paper.scheduler.SchedulerAdapter
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class LiveStatusCache(
    private val plugin: UniStreamerPlugin,
    private val scheduler: SchedulerAdapter,
    private val backendClient: BackendClient,
    private val intervalTicks: Long,
) {
    private val live = ConcurrentHashMap<UUID, String>()
    private var task: ScheduledTask? = null

    fun start() {
        task = scheduler.runAsyncTimer(intervalTicks) { refresh() }
        scheduler.runAsync { refresh() }
    }

    fun stop() {
        task?.cancel()
        live.clear()
    }

    fun isLive(uuid: UUID): Boolean = live.containsKey(uuid)

    fun badge(uuid: UUID): String = live[uuid].orEmpty()

    fun refresh() {
        val uuids = plugin.server.onlinePlayers.map { it.uniqueId }
        if (uuids.isEmpty()) {
            live.clear()
            return
        }
        runCatching {
            backendClient.fetchStatuses(uuids)
        }.onSuccess { statuses ->
            live.clear()
            statuses.filter { it.live }.forEach { live[UUID.fromString(it.minecraftUuid)] = it.badge }
        }.onFailure {
            plugin.logger.warning("Unable to refresh UniStreamer live status: ${it.message}")
        }
    }
}
