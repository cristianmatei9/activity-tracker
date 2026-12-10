package com.example.activitytracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.activitytracker.model.Activity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {

    @Query("SELECT * FROM activities ORDER BY id")
    suspend fun getAll(): List<Activity>

    @Query("SELECT * FROM activities WHERE id = :id")
    suspend fun getById(id: Int): Activity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(activity: Activity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(activities: List<Activity>)

    @Query("DELETE FROM activities")
    suspend fun deleteAll()

    @Query("SELECT * FROM activities ORDER BY id")
    fun observeAll(): Flow<List<Activity>>

    @Transaction
    suspend fun replaceAll(activities: List<Activity>) {
        deleteAll()
        insertAll(activities)
    }
}