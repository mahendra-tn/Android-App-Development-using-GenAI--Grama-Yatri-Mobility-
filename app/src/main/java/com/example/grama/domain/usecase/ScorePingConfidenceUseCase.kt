package com.example.grama.domain.usecase

import com.example.grama.domain.model.Confidence
import com.example.grama.domain.model.Ping
import com.example.grama.domain.model.Route
import javax.inject.Inject
import kotlin.math.abs

class ScorePingConfidenceUseCase @Inject constructor() {
    operator fun invoke(route: Route, candidate: Ping, previousPing: Ping?, now: Long = System.currentTimeMillis()): Confidence {
        if (previousPing == null || previousPing.userId != candidate.userId) {
            return Confidence.HIGH
        }

        val previousIndex = route.stops.indexOfFirst { it.id == previousPing.stopId }
        val candidateIndex = route.stops.indexOfFirst { it.id == candidate.stopId }
        if (previousIndex < 0 || candidateIndex < 0) {
            return Confidence.LOW
        }

        val minutesSincePrevious = (now - previousPing.timestamp) / 60_000L
        val routeMinutesBetweenStops = route.avgTravelMins
            .drop(minOf(previousIndex, candidateIndex))
            .take(abs(candidateIndex - previousIndex))
            .sum()

        return if (minutesSincePrevious <= 5 && routeMinutesBetweenStops > 15) {
            Confidence.LOW
        } else {
            Confidence.HIGH
        }
    }
}
