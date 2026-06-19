package com.v4r1n.unistreamer.paper.scheduler

import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import org.bukkit.Bukkit
import org.bukkit.entity.Entity
import org.bukkit.plugin.Plugin
import java.util.concurrent.TimeUnit

class SchedulerAdapter(private val plugin: Plugin) {
    fun runGlobal(task: () -> Unit): ScheduledTask =
        Bukkit.getGlobalRegionScheduler().run(plugin) { task() }

    fun runDelayed(delayTicks: Long, task: () -> Unit): ScheduledTask =
        Bukkit.getGlobalRegionScheduler().runDelayed(plugin, { task() }, delayTicks.coerceAtLeast(1))

    fun runGlobalTimer(periodTicks: Long, delayTicks: Long = periodTicks, task: () -> Unit): ScheduledTask =
        Bukkit.getGlobalRegionScheduler()
            .runAtFixedRate(plugin, { task() }, delayTicks.coerceAtLeast(1), periodTicks.coerceAtLeast(1))

    fun runEntity(entity: Entity, task: () -> Unit, retired: () -> Unit = {}) {
        entity.scheduler.run(plugin, { task() }, retired)
    }

    fun runAsync(task: () -> Unit): ScheduledTask =
        Bukkit.getAsyncScheduler().runNow(plugin) { task() }

    fun runAsyncTimer(periodTicks: Long, delayTicks: Long = periodTicks, task: () -> Unit): ScheduledTask =
        Bukkit.getAsyncScheduler().runAtFixedRate(
            plugin,
            { task() },
            delayTicks.coerceAtLeast(1) * 50,
            periodTicks.coerceAtLeast(1) * 50,
            TimeUnit.MILLISECONDS,
        )
}
