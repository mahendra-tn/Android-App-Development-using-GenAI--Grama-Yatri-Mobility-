package com.example.grama.domain.usecase

import com.example.grama.domain.model.Confidence
import com.example.grama.domain.model.Ping
import com.example.grama.domain.model.Route
import com.example.grama.domain.model.Stop
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ScorePingConfidenceUseCaseTest {
    private val useCase = ScorePingConfidenceUseCase()

    @Test
    fun `same user jumping far stops within five minutes is low confidence`() {
        val route = Route(
            id = "r1",
            stops = listOf(Stop("s1", "A"), Stop("s2", "B"), Stop("s3", "C")),
            avgTravelMins = listOf(10, 12)
        )
        val previous = Ping(stopId = "s1", userId = "u1", reporterName = "Ravi", timestamp = 1_000L)
        val candidate = Ping(stopId = "s3", userId = "u1", reporterName = "Ravi")

        val result = useCase(route, candidate, previous, now = 1_000L + 4 * 60_000L)

        assertEquals(Confidence.LOW, result)
    }
}
