package com.example.grama.ui.route

import app.cash.turbine.test
import com.example.grama.core.util.UiState
import com.example.grama.domain.model.Route
import com.example.grama.domain.model.RouteUiData
import com.example.grama.domain.model.PingType
import com.example.grama.domain.model.StopEta
import com.example.grama.domain.model.StopStatus
import com.example.grama.domain.usecase.GetRouteUiDataUseCase
import com.example.grama.domain.usecase.ScorePingConfidenceUseCase
import com.example.grama.domain.usecase.SubmitAlertUseCase
import com.example.grama.domain.usecase.SubmitPingUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RouteViewModelTest {

    private val getRouteUiDataUseCase: GetRouteUiDataUseCase = mockk()
    private val submitPingUseCase: SubmitPingUseCase = mockk()
    private val submitAlertUseCase: SubmitAlertUseCase = mockk()
    private val scorePingConfidenceUseCase = ScorePingConfidenceUseCase()
    private lateinit var viewModel: RouteViewModel
    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = RouteViewModel(
            getRouteUiDataUseCase,
            submitPingUseCase,
            submitAlertUseCase,
            scorePingConfidenceUseCase
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadRoute updates uiState with success`() = runTest {
        val routeId = "r1"
        val etas = listOf(StopEta("s1", "Stop 1", null, StopStatus.FUTURE))
        val routeUiData = RouteUiData(route = Route(id = routeId), stopEtas = etas)
        every { getRouteUiDataUseCase(routeId) } returns flowOf(routeUiData)

        viewModel.uiState.test {
            assertEquals(UiState.Loading, awaitItem())
            viewModel.loadRoute(routeId)
            assertEquals(UiState.Success(routeUiData), awaitItem())
        }
    }

    @Test
    fun `submitPing calls use case and emits result`() = runTest {
        coEvery { submitPingUseCase(any()) } returns "p1"

        viewModel.submitPing("r1", "s1", PingType.ON_BUS, "Ravi", "u1")

        viewModel.pingResult.test {
            assertEquals("Thank you Ravi, ETA updated for 0 stops.", awaitItem())
        }
        
        coVerify { submitPingUseCase(any()) }
    }
}
