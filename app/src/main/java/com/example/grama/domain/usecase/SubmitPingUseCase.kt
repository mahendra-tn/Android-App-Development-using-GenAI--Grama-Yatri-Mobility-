package com.example.grama.domain.usecase

import com.example.grama.domain.model.Ping
import com.example.grama.domain.repository.RouteRepository
import javax.inject.Inject

class SubmitPingUseCase @Inject constructor(
    private val repository: RouteRepository
) {
    suspend operator fun invoke(ping: Ping): String {
        require(ping.routeId.isNotBlank()) { "Route is required" }
        require(ping.stopId.isNotBlank()) { "Stop is required" }
        require(ping.userId.isNotBlank()) { "Signed-in user is required" }
        require(ping.reporterName.isNotBlank()) { "Reporter name is required" }

        return repository.submitPing(ping)
    }
}
