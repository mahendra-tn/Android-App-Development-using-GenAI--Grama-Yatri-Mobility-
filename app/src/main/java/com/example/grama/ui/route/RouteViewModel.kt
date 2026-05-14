package com.example.grama.ui.route

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grama.core.util.UiState
import com.example.grama.domain.model.Alert
import com.example.grama.domain.model.Confidence
import com.example.grama.domain.model.Ping
import com.example.grama.domain.model.PingType
import com.example.grama.domain.model.RouteUiData
import com.example.grama.domain.usecase.GetRouteUiDataUseCase
import com.example.grama.domain.usecase.ScorePingConfidenceUseCase
import com.example.grama.domain.usecase.SubmitAlertUseCase
import com.example.grama.domain.usecase.SubmitPingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RouteViewModel @Inject constructor(
    private val getRouteUiDataUseCase: GetRouteUiDataUseCase,
    private val submitPingUseCase: SubmitPingUseCase,
    private val submitAlertUseCase: SubmitAlertUseCase,
    private val scorePingConfidenceUseCase: ScorePingConfidenceUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<RouteUiData>>(UiState.Loading)
    val uiState: StateFlow<UiState<RouteUiData>> = _uiState.asStateFlow()

    private val _pingResult = MutableSharedFlow<String>()
    val pingResult: SharedFlow<String> = _pingResult.asSharedFlow()

    private val _alertResult = MutableSharedFlow<String>()
    val alertResult: SharedFlow<String> = _alertResult.asSharedFlow()

    private var routeJob: Job? = null

    fun loadRoute(routeId: String) {
        routeJob?.cancel()
        routeJob = viewModelScope.launch {
            _uiState.value = UiState.Loading
            getRouteUiDataUseCase(routeId)
                .catch { e -> _uiState.value = UiState.Error(e.message ?: "Unknown error") }
                .collect { routeData ->
                    _uiState.value = UiState.Success(routeData)
                }
        }
    }

    fun submitPing(routeId: String, stopId: String, type: PingType, userName: String, userId: String) {
        viewModelScope.launch {
            val currentData = (uiState.value as? UiState.Success)?.data
            val basePing = Ping(
                routeId = routeId,
                stopId = stopId,
                type = type,
                reporterName = userName,
                userId = userId
            )
            val confidence = currentData?.let { data ->
                scorePingConfidenceUseCase(data.route, basePing, data.latestPing)
            } ?: Confidence.HIGH
            val ping = basePing.copy(confidence = confidence)
            try {
                submitPingUseCase(ping)
                val updatedStops = updatedStopCount(stopId)
                _pingResult.emit("Thank you $userName, ETA updated for $updatedStops stops.")
            } catch (e: Exception) {
                _pingResult.emit(e.message ?: "Could not submit ping.")
            }
        }
    }

    fun submitAlert(routeId: String, message: String, userName: String) {
        viewModelScope.launch {
            try {
                submitAlertUseCase(
                    Alert(
                        routeId = routeId,
                        message = message,
                        reporterName = userName
                    )
                )
                _alertResult.emit("Alert shared by $userName.")
            } catch (e: Exception) {
                _alertResult.emit(e.message ?: "Could not submit alert.")
            }
        }
    }

    private fun updatedStopCount(stopId: String): Int {
        val routeData = (uiState.value as? UiState.Success)?.data ?: return 0
        val stopIndex = routeData.route.stops.indexOfFirst { it.id == stopId }
        return if (stopIndex >= 0) routeData.route.stops.size - stopIndex else 0
    }
}
