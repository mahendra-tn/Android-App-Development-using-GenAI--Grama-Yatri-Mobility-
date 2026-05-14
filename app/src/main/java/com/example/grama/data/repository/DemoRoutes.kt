package com.example.grama.data.repository

import com.example.grama.domain.model.Route
import com.example.grama.domain.model.Stop

internal fun demoRouteFor(routeIds: List<String>): Route? {
    if ("route_demo_001" !in routeIds) return null

    return Route(
        id = "route_demo_001",
        name = "Route Demo 001",
        stops = listOf(
            Stop(id = "stop_001", name = "Central Bus Stand", order = 0),
            Stop(id = "stop_002", name = "Market Junction", order = 1),
            Stop(id = "stop_003", name = "Primary Health Centre", order = 2),
            Stop(id = "stop_004", name = "Government School", order = 3),
            Stop(id = "stop_005", name = "Village Office", order = 4)
        ),
        avgTravelMins = listOf(5, 4, 6, 5)
    )
}

