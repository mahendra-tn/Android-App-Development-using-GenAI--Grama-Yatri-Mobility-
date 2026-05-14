package com.example.grama.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.grama.data.local.dao.RouteDao
import com.example.grama.data.local.entity.RouteEntity

@Database(entities = [RouteEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun routeDao(): RouteDao
}
