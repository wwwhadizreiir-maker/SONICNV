package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vpn_logs")
data class VPNLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val serverName: String,
    val serverType: String,
    val address: String,
    val connectTimeMillis: Long = System.currentTimeMillis(),
    val durationSeconds: Int = 0,
    val downloadedBytes: Long = 0L,
    val uploadedBytes: Long = 0L
)
