package com.example.grama.domain.usecase

import com.example.grama.domain.model.RouteUiData
import com.example.grama.domain.repository.RouteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class GetRouteUiDataUseCase @Inject constructor(
    private val repository: RouteRepository,
    private val getLiveEtaUseCase: GetLiveEtaUseCase
) {
    operator fun invoke(routeId: String): Flow<RouteUiData> = flow {
        val route = repository.getRoute(routeId)
        val resolvedRouteId = route.id.ifBlank { routeId }
        combine(
            repository.getLivePings(resolvedRouteId),
            repository.getLiveAlerts(resolvedRouteId)
        ) { pings, alerts ->
            RouteUiData(
                route = route,
                stopEtas = getLiveEtaUseCase.calculateEtas(route, pings),
                latestAlert = alerts.firstOrNull(),
                latestPing = pings
                    .filter { ping ->
                        ping.reporterName.isNotBlank() &&
                            route.stops.any { it.id == ping.stopId }
                    }
                    .maxByOrNull { it.timestamp }
            )
        }.collect { emit(it) }
    }
}
