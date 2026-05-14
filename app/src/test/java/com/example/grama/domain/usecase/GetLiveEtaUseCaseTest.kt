package com.example.grama.domain.usecase

import app.cash.turbine.test
import com.example.grama.domain.model.*
import com.example.grama.domain.repository.RouteRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GetLiveEtaUseCaseTest {

    private val repository: RouteRepository = mockk()
    private val useCase = GetLiveEtaUseCase(repository)

    @Test
    fun `when no pings, all stops are future and eta is null`() = runTest {
        val routeId = "r1"
        val route = Route(
            id = routeId,
            stops = listOf(Stop("s1", "Stop 1"), Stop("s2", "Stop 2")),
            avgTravelMins = listOf(10)
        )
        
        coEvery { repository.getRoute(routeId) } returns route
        every { repository.getLivePings(routeId) } returns flowOf(emptyList())

        useCase(routeId).test {
            val result = awaitItem()
            assertEquals(2, result.size)
            assertEquals(StopStatus.FUTURE, result[0].status)
            assertEquals(null, result[0].estimatedArrivalTime)
            awaitComplete()
        }
    }

    @Test
    fun `when bus is at first stop, subsequent stop has correct ETA`() = runTest {
        val routeId = "r1"
        val now = System.currentTimeMillis()
        val route = Route(
            id = routeId,
            stops = listOf(Stop("s1", "Stop 1"), Stop("s2", "Stop 2")),
            avgTravelMins = listOf(10)
        )
        val pings = listOf(
            Ping(stopId = "s1", timestamp = now, reporterName = "Ravi", confidence = Confidence.HIGH)
        )

        coEvery { repository.getRoute(routeId) } returns route
        every { repository.getLivePings(routeId) } returns flowOf(pings)

        useCase(routeId).test {
            val result = awaitItem()
            assertEquals(StopStatus.CURRENT, result[0].status)
            assertEquals(now, result[0].estimatedArrivalTime)
            
            assertEquals(StopStatus.FUTURE, result[1].status)
            assertEquals(now + 10 * 60 * 1000L, result[1].estimatedArrivalTime)
            awaitComplete()
        }
    }

    @Test
    fun `low confidence ping is ignored for ETA`() = runTest {
        val routeId = "r1"
        val now = System.currentTimeMillis()
        val route = Route(
            id = routeId,
            stops = listOf(Stop("s1", "Stop 1"), Stop("s2", "Stop 2")),
            avgTravelMins = listOf(10)
        )
        val pings = listOf(
            Ping(stopId = "s1", timestamp = now, reporterName = "Ravi", confidence = Confidence.LOW)
        )

        coEvery { repository.getRoute(routeId) } returns route
        every { repository.getLivePings(routeId) } returns flowOf(pings)

        useCase(routeId).test {
            val result = awaitItem()
            assertEquals(StopStatus.FUTURE, result[0].status)
            assertEquals(null, result[0].estimatedArrivalTime)
            awaitComplete()
        }
    }
}
