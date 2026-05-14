package com.example.grama.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.grama.domain.model.Route
import com.example.grama.domain.model.Stop
import org.json.JSONArray

@Entity(tableName = "routes")
data class RouteEntity(
    @PrimaryKey val id: String,
    val name: String,
    val stopsJson: String,
    val avgTravelMinsJson: String
)

fun Route.toEntity(): RouteEntity {
    val stopsArray = JSONArray()
    stops.forEach { stop ->
        stopsArray.put(
            org.json.JSONObject()
                .put("id", stop.id)
                .put("name", stop.name)
                .put("order", stop.order)
        )
    }

    val travelArray = JSONArray()
    avgTravelMins.forEach { travelArray.put(it) }

    return RouteEntity(
        id = id,
        name = name,
        stopsJson = stopsArray.toString(),
        avgTravelMinsJson = travelArray.toString()
    )
}

fun RouteEntity.toDomain(): Route {
    val stopsArray = JSONArray(stopsJson)
    val stops = buildList {
        for (index in 0 until stopsArray.length()) {
            val item = stopsArray.getJSONObject(index)
            add(
                Stop(
                    id = item.getString("id"),
                    name = item.getString("name"),
                    order = item.optInt("order", index)
                )
            )
        }
    }

    val travelArray = JSONArray(avgTravelMinsJson)
    val avgTravelMins = buildList {
        for (index in 0 until travelArray.length()) {
            add(travelArray.getInt(index))
        }
    }

    return Route(id = id, name = name, stops = stops, avgTravelMins = avgTravelMins)
}
