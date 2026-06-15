package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.dao.VPNLogDao
import com.example.data.dao.VPNServerDao
import com.example.data.dao.VPNSubscriptionDao
import com.example.data.model.VPNServer
import com.example.data.model.VPNSubscription
import com.example.data.model.VPNLog

@Database(entities = [VPNServer::class, VPNSubscription::class, VPNLog::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vpnServerDao(): VPNServerDao
    abstract fun vpnSubscriptionDao(): VPNSubscriptionDao
    abstract fun vpnLogDao(): VPNLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "vira_vpn_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
