package com.example.grama.domain.model

data class Route(
    val id: String = "",
    val name: String = "",
    val stops: List<Stop> = emptyList(),
    val avgTravelMins: List<Int> = emptyList()
)

data class Stop(
    val id: String = "",
    val name: String = "",
    val order: Int = 0
)

enum class PingType { ON_BUS, PASSED }
enum class Confidence { LOW, MEDIUM, HIGH }

data class Ping(
    val id: String = "",
    val routeId: String = "",
    val stopId: String = "",
    val userId: String = "",
    val reporterName: String = "",
    val type: PingType = PingType.PASSED,
    val timestamp: Long = 0L,
    val confidence: Confidence = Confidence.HIGH
)

data class StopEta(
    val stopId: String,
    val stopName: String,
    val estimatedArrivalTime: Long?,
    val status: StopStatus
)

enum class StopStatus { PAST, CURRENT, FUTURE }

data class Alert(
    val id: String = "",
    val routeId: String = "",
    val message: String = "",
    val reporterName: String = "",
    val timestamp: Long = 0L
)

data class RouteUiData(
    val route: Route,
    val stopEtas: List<StopEta>,
    val latestAlert: Alert? = null,
    val latestPing: Ping? = null
)
