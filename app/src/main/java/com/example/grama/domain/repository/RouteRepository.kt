package com.example.grama.domain.repository

import com.example.grama.domain.model.Ping
import com.example.grama.domain.model.Route
import com.example.grama.domain.model.Alert
import kotlinx.coroutines.flow.Flow

interface RouteRepository {
    suspend fun getRoute(routeId: String): Route
    fun getLivePings(routeId: String): Flow<List<Ping>>
    fun getLiveAlerts(routeId: String): Flow<List<Alert>>
    suspend fun submitPing(ping: Ping): String
    suspend fun submitAlert(alert: Alert): String
}
