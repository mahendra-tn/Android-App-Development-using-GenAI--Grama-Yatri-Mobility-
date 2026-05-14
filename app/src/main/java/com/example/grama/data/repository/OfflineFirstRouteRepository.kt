package com.example.grama.data.repository

import com.example.grama.data.local.dao.RouteDao
import com.example.grama.data.local.entity.toEntity
import com.example.grama.data.local.entity.toDomain
import com.example.grama.domain.model.Alert
import com.example.grama.domain.model.Ping
import com.example.grama.domain.model.Route
import com.example.grama.domain.repository.RouteRepository
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import javax.inject.Inject

class OfflineFirstRouteRepository @Inject constructor(
    private val db: FirebaseDatabase,
    private val routeDao: RouteDao
) : RouteRepository {

    override suspend fun getRoute(routeId: String): Route {
        val routeIds = routeId.routeIdCandidates()
        val cachedRoute = routeIds.firstNotNullOfOrNull { candidate ->
            routeDao.getRouteById(candidate)?.toDomain()?.takeIf { it.stops.isNotEmpty() }
        }

        val remoteRoute = try {
            withTimeoutOrNull(FIREBASE_ROUTE_TIMEOUT_MS) {
                routeIds.firstNotNullOfOrNull { candidate ->
                    val snapshot = db.getReference("routes").child(candidate).readOnce()
                    snapshot.toRoute(candidate).takeIf { it.stops.isNotEmpty() }
                }
            }
        } catch (e: Exception) {
            null
        }

        remoteRoute?.let { routeDao.insertRoute(it.toEntity()) }
        val bundledRoute = demoRouteFor(routeIds)
        bundledRoute?.let { routeDao.insertRoute(it.toEntity()) }
        return cachedRoute ?: remoteRoute
            ?: bundledRoute
            ?: throw IllegalStateException("Route data not found for \"$routeId\".")
    }

    override fun getLivePings(routeId: String): Flow<List<Ping>> = callbackFlow {
        val ref = db.getReference("pings").child(routeId)
        val pings = linkedMapOf<String, Ping>()
        trySend(emptyList())
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                snapshot.toPing(routeId)?.let { ping ->
                    pings[ping.id] = ping
                    trySend(pings.values.sortedBy { it.timestamp })
                }
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                snapshot.toPing(routeId)?.let { ping ->
                    pings[ping.id] = ping
                    trySend(pings.values.sortedBy { it.timestamp })
                }
            }

            override fun onChildRemoved(snapshot: DataSnapshot) {
                pings.remove(snapshot.key)
                trySend(pings.values.sortedBy { it.timestamp })
            }

            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) = Unit
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addChildEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    override fun getLiveAlerts(routeId: String): Flow<List<Alert>> = callbackFlow {
        val ref = db.getReference("alerts").child(routeId).limitToLast(10)
        val alerts = linkedMapOf<String, Alert>()
        trySend(emptyList())
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                snapshot.toAlert(routeId)?.let { alert ->
                    alerts[alert.id] = alert
                    trySend(alerts.values.sortedByDescending { it.timestamp })
                }
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                snapshot.toAlert(routeId)?.let { alert ->
                    alerts[alert.id] = alert
                    trySend(alerts.values.sortedByDescending { it.timestamp })
                }
            }

            override fun onChildRemoved(snapshot: DataSnapshot) {
                alerts.remove(snapshot.key)
                trySend(alerts.values.sortedByDescending { it.timestamp })
            }

            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) = Unit
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addChildEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    override suspend fun submitPing(ping: Ping): String {
        val ref = db.getReference("pings").child(ping.routeId).push()
        val pingId = requireNotNull(ref.key) { "Unable to allocate ping id" }
        ref.setValue(
            mapOf(
                "id" to pingId,
                "routeId" to ping.routeId,
                "stopId" to ping.stopId,
                "userId" to ping.userId,
                "reporterName" to ping.reporterName,
                "type" to ping.type.name,
                "timestamp" to ServerValue.TIMESTAMP,
                "confidence" to ping.confidence.name
            )
        ).await()
        return pingId
    }

    override suspend fun submitAlert(alert: Alert): String {
        val ref = db.getReference("alerts").child(alert.routeId).push()
        val alertId = requireNotNull(ref.key) { "Unable to allocate alert id" }
        ref.setValue(
            mapOf(
                "id" to alertId,
                "routeId" to alert.routeId,
                "message" to alert.message,
                "reporterName" to alert.reporterName,
                "timestamp" to ServerValue.TIMESTAMP
            )
        ).await()
        return alertId
    }
}

private const val FIREBASE_ROUTE_TIMEOUT_MS = 5_000L


private suspend fun com.google.firebase.database.DatabaseReference.readOnce(): DataSnapshot =
    suspendCancellableCoroutine { continuation ->
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                continuation.resume(snapshot)
            }

            override fun onCancelled(error: DatabaseError) {
                continuation.resumeWithException(error.toException())
            }
        }
        addListenerForSingleValueEvent(listener)
        continuation.invokeOnCancellation { removeEventListener(listener) }
    }

private fun DataSnapshot.toRoute(routeId: String): Route {
    val route = getValue(Route::class.java) ?: Route()
    return route.copy(id = route.id.ifBlank { key ?: routeId })
}

private fun DataSnapshot.toPing(routeId: String): Ping? {
    val value = getValue(Ping::class.java) ?: return null
    return value.copy(id = value.id.ifBlank { key.orEmpty() }, routeId = value.routeId.ifBlank { routeId })
}

private fun DataSnapshot.toAlert(routeId: String): Alert? {
    val value = getValue(Alert::class.java) ?: return null
    return value.copy(id = value.id.ifBlank { key.orEmpty() }, routeId = value.routeId.ifBlank { routeId })
}
