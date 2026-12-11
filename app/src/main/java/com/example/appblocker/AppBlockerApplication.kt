package com.example.appblocker

import android.app.Application
import androidx.room.Room
import com.example.appblocker.data.AppDatabase
import com.example.appblocker.data.BlockedAppDao

class AppBlockerApplication : Application() {

    companion object {
        @Volatile private var INSTANCE: AppBlockerApplication? = null
        fun getInstance(): AppBlockerApplication = INSTANCE!!
    }

    private val database by lazy { Room.databaseBuilder(this, AppDatabase::class.java, "app_blocker.db").build() }

    val blockedAppDao: BlockedAppDao = database.blockedAppDao()

    override fun onCreate() {
        super.onCreate()
        INSTANCE = this
    }
}