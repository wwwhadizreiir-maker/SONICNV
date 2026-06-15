package com.example.data.dao

import androidx.room.*
import com.example.data.model.VPNServer
import kotlinx.coroutines.flow.Flow

@Dao
interface VPNServerDao {
    @Query("SELECT * FROM vpn_servers ORDER BY isFavorite DESC, ping ASC, id DESC")
    fun getAllServersFlow(): Flow<List<VPNServer>>

    @Query("SELECT * FROM vpn_servers WHERE id = :id")
    suspend fun getServerById(id: Int): VPNServer?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServer(server: VPNServer): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServers(servers: List<VPNServer>)

    @Update
    suspend fun updateServer(server: VPNServer)

    @Delete
    suspend fun deleteServer(server: VPNServer)

    @Query("DELETE FROM vpn_servers WHERE id = :id")
    suspend fun deleteServerById(id: Int)

    @Query("DELETE FROM vpn_servers WHERE isAddedManually = 0")
    suspend fun clearSubscriptionServers()

    @Query("UPDATE vpn_servers SET ping = :ping WHERE id = :id")
    suspend fun updatePing(id: Int, ping: Int)

    @Query("UPDATE vpn_servers SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Int, isFavorite: Boolean)
}
