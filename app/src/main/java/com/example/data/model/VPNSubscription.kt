package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vpn_subscriptions")
data class VPNSubscription(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val url: String, // Subscription URL, or @channel (Telegram handle)
    val totalBytes: Long = 0, // Total traffic in bytes (e.g. 100 GB)
    val usedBytes: Long = 0, // Used traffic in bytes (download + upload)
    val isTelegramChannel: Boolean = false,
    val expireTimestamp: Long = 0, // 0 means no expiration
    val lastUpdated: Long = System.currentTimeMillis()
)
