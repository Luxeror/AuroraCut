package com.luxeron.auroracut.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ProjectEntity::class, Moment::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
abstract class AuroraDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun momentDao(): MomentDao
}
