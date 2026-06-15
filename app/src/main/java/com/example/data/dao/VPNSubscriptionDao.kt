package com.example.data.dao

import androidx.room.*
import com.example.data.model.VPNSubscription
import kotlinx.coroutines.flow.Flow

@Dao
interface VPNSubscriptionDao {
    @Query("SELECT * FROM vpn_subscriptions ORDER BY id DESC")
    fun getAllSubscriptionsFlow(): Flow<List<VPNSubscription>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubscription(subscription: VPNSubscription): Long

    @Update
    suspend fun updateSubscription(subscription: VPNSubscription)

    @Delete
    suspend fun deleteSubscription(subscription: VPNSubscription)

    @Query("SELECT * FROM vpn_subscriptions WHERE url = :url LIMIT 1")
    suspend fun getSubscriptionByUrl(url: String): VPNSubscription?
}
