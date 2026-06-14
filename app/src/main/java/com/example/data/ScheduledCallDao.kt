package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduledCallDao {
    @Query("SELECT * FROM scheduled_calls ORDER BY scheduledAt ASC")
    fun getAllCalls(): Flow<List<ScheduledCall>>

    @Query("SELECT * FROM scheduled_calls WHERE id = :id")
    suspend fun getCallById(id: Int): ScheduledCall?

    @Query("SELECT * FROM scheduled_calls WHERE status = 'pending' AND scheduledAt <= :time")
    suspend fun getPendingCallsBeforeOrAt(time: Long): List<ScheduledCall>
    
    @Query("SELECT * FROM scheduled_calls WHERE status = 'pending'")
    suspend fun getPendingCalls(): List<ScheduledCall>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCall(call: ScheduledCall): Long

    @Update
    suspend fun updateCall(call: ScheduledCall)

    @Query("DELETE FROM scheduled_calls WHERE id = :id")
    suspend fun deleteCallById(id: Int)
}
