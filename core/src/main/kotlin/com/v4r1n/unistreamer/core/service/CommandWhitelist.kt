package com.v4r1n.unistreamer.core.service

class CommandWhitelist(private val allowedRoots: Set<String>) {
    fun isAllowed(command: String): Boolean {
        val trimmed = command.trim()
        if (trimmed.isBlank()) return false
        if (trimmed.contains('\n') || trimmed.contains('\r') || trimmed.contains(';')) return false
        val root = trimmed.removePrefix("/").substringBefore(' ').lowercase()
        return root in allowedRoots.map { it.lowercase() }
    }
}
