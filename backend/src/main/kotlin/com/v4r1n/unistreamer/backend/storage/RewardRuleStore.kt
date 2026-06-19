package com.v4r1n.unistreamer.backend.storage

import org.jdbi.v3.core.Jdbi
import org.yaml.snakeyaml.Yaml

class RewardRuleStore(private val jdbi: Jdbi) {
    fun syncBundledRules() {
        val stream = javaClass.classLoader.getResourceAsStream("reward-rules.yml") ?: return
        val root = Yaml().load<Map<String, Any>>(stream) ?: return
        val rules = root["rules"] as? List<*> ?: return

        jdbi.useHandle<Exception> { handle ->
            for (item in rules) {
                val rule = item as? Map<*, *> ?: continue
                val key = rule["key"]?.toString().orEmpty()
                if (key.isBlank()) continue
                handle.createUpdate(
                    """
                    INSERT INTO reward_rule (
                        rule_key, platform, enabled, minimum_live_seconds,
                        cooldown_policy, command_template, auto_approve
                    ) VALUES (
                        :rule_key, :platform, :enabled, :minimum_live_seconds,
                        :cooldown_policy, :command_template, :auto_approve
                    )
                    ON DUPLICATE KEY UPDATE
                        platform = VALUES(platform),
                        enabled = VALUES(enabled),
                        minimum_live_seconds = VALUES(minimum_live_seconds),
                        cooldown_policy = VALUES(cooldown_policy),
                        command_template = VALUES(command_template),
                        auto_approve = VALUES(auto_approve)
                    """.trimIndent(),
                )
                    .bind("rule_key", key)
                    .bind("platform", rule["platform"]?.toString() ?: "TWITCH")
                    .bind("enabled", rule["enabled"]?.toString()?.toBooleanStrictOrNull() ?: true)
                    .bind("minimum_live_seconds", rule["minimum-live-seconds"]?.toString()?.toLongOrNull() ?: 7200L)
                    .bind("cooldown_policy", rule["cooldown-policy"]?.toString() ?: "DAILY")
                    .bind("command_template", rule["command-template"]?.toString().orEmpty())
                    .bind("auto_approve", rule["auto-approve"]?.toString()?.toBooleanStrictOrNull() ?: true)
                    .execute()
            }
        }
    }
}
