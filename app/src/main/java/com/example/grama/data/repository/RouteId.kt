package com.example.grama.data.repository

internal fun String.routeIdCandidates(): List<String> {
    val trimmed = trim()
    if (trimmed.isEmpty()) return emptyList()

    val normalized = trimmed
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')

    val withoutRoutePrefix = normalized.removePrefix("route_")

    return buildList {
        add(trimmed)
        add(normalized)
        if (withoutRoutePrefix.isNotBlank()) {
            add("route_$withoutRoutePrefix")
            add(withoutRoutePrefix)
        }
    }.distinct()
}

