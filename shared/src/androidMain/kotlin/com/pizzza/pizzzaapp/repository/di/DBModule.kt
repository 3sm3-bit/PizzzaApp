package com.pizzza.pizzzaapp.repository.di

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pizzza.pizzzaapp.repository.db.manager.AppDataBase
import com.pizzza.pizzzaapp.repository.AndroidConnectivityManager
import com.pizzza.pizzzaapp.repository.utils.ConnectivityManager
import org.koin.dsl.module

actual val dbModule = module {
    single<ConnectivityManager> { AndroidConnectivityManager(get()) }
    
    single<AppDataBase> {
        val context: Context = get()
        val dbFile = context.getDatabasePath("pizzza_appclient.db")
        Room.databaseBuilder<AppDataBase>(
            context = context,
            name = dbFile.absolutePath
        )
            .fallbackToDestructiveMigration(true)
            .fallbackToDestructiveMigrationOnDowngrade(true)
            .setDriver(BundledSQLiteDriver())
            .build()
    }
}
