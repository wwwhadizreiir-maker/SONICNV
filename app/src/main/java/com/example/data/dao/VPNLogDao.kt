package com.example.data.dao

import androidx.room.*
import com.example.data.model.VPNLog
import kotlinx.coroutines.flow.Flow

@Dao
interface VPNLogDao {
    @Query("SELECT * FROM vpn_logs ORDER BY connectTimeMillis DESC")
    fun getAllLogsFlow(): Flow<List<VPNLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: VPNLog): Long

    @Query("DELETE FROM vpn_logs")
    suspend fun clearAllLogs()

    @Query("DELETE FROM vpn_logs WHERE id = :id")
    suspend fun deleteLogById(id: Int)
}
