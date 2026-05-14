package com.example.grama.domain.usecase

import com.example.grama.domain.model.Alert
import com.example.grama.domain.repository.RouteRepository
import javax.inject.Inject

class SubmitAlertUseCase @Inject constructor(
    private val repository: RouteRepository
) {
    suspend operator fun invoke(alert: Alert): String {
        require(alert.routeId.isNotBlank()) { "Route is required" }
        require(alert.message.isNotBlank()) { "Alert message is required" }
        require(alert.reporterName.isNotBlank()) { "Reporter name is required" }

        return repository.submitAlert(alert.copy(message = alert.message.trim()))
    }
}
