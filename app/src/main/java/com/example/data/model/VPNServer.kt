package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "vpn_servers")
data class VPNServer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // "VLESS", "VMESS", "TROJAN", "SS"
    val address: String,
    val port: Int,
    val uuid: String, // UUID, password, or key
    val rawConfig: String, // Full original configuration link
    val ping: Int = -1, // latency in milliseconds, -1 means untested
    val isFavorite: Boolean = false,
    val isAddedManually: Boolean = false,
    val addedAt: Long = System.currentTimeMillis()
) : Serializable
