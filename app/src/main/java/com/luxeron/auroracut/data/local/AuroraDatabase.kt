package com.luxeron.auroracut.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [ProjectEntity::class], version = 1, exportSchema = true)
abstract class AuroraDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
}
