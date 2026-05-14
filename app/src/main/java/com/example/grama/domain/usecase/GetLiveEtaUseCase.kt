package com.example.grama.domain.usecase

import com.example.grama.domain.model.*
import com.example.grama.domain.repository.RouteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GetLiveEtaUseCase @Inject constructor(
    private val repository: RouteRepository
) {
    operator fun invoke(routeId: String): Flow<List<StopEta>> {
        return repository.getLivePings(routeId).map { pings ->
            val route = repository.getRoute(routeId)
            calculateEtas(route, pings)
        }
    }

    fun calculateEtas(route: Route, pings: List<Ping>, now: Long = System.currentTimeMillis()): List<StopEta> {
        val latestValidPing = latestValidPing(route, pings, now)
        val pingIndex = latestValidPing?.let { ping ->
            route.stops.indexOfFirst { it.id == ping.stopId }.takeIf { it >= 0 }
        }

        return route.stops.mapIndexed { index, stop ->
            val eta = if (latestValidPing != null && pingIndex != null && index >= pingIndex) {
                val travelTimeMins = route.avgTravelMins
                    .drop(pingIndex)
                    .take(index - pingIndex)
                    .sum()
                latestValidPing.timestamp + (travelTimeMins * 60 * 1000L)
            } else {
                null
            }

            val status = when {
                pingIndex == null -> StopStatus.FUTURE
                index < pingIndex -> StopStatus.PAST
                index == pingIndex -> StopStatus.CURRENT
                else -> StopStatus.FUTURE
            }

            StopEta(stop.id, stop.name, eta, status)
        }
    }

    fun latestValidPing(route: Route, pings: List<Ping>, now: Long = System.currentTimeMillis()): Ping? {
        val stalenessThreshold = now - (route.avgTravelMins.sum() * 2 * 60 * 1000L)

        return pings
            .filter { ping ->
                ping.timestamp >= stalenessThreshold &&
                    ping.confidence != Confidence.LOW &&
                    ping.reporterName.isNotBlank() &&
                    route.stops.any { it.id == ping.stopId }
            }
            .maxByOrNull { it.timestamp }
    }
}
