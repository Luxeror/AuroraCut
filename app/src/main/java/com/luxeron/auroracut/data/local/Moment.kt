package com.luxeron.auroracut.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.luxeron.auroracut.domain.media.VideoAsset
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "moments", primaryKeys = ["uri", "positionMs"])
data class Moment(
    val uri: String,
    val positionMs: Long,
    val title: String,
    val savedAtMs: Long,
    val automatic: Boolean,
) {
    fun video() = VideoAsset(uri, uri, title, 0, 0, 0, 0, 0, null)
}

@Dao
interface MomentDao {
    @Query("SELECT * FROM moments ORDER BY savedAtMs DESC, uri, positionMs")
    fun observe(): Flow<List<Moment>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(items: List<Moment>): List<Long>

    @Delete
    suspend fun delete(item: Moment)

    @Query("SELECT EXISTS(SELECT 1 FROM moments WHERE uri = :uri)")
    suspend fun contains(uri: String): Boolean
}
