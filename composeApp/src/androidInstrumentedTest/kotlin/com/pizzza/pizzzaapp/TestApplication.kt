package com.pizzza.pizzzaapp

import android.app.Application
import com.pizzza.pizzzaapp.di.initKoin
import com.pizzza.pizzzaapp.di.viewModelModule
import org.koin.android.ext.koin.androidContext

/**
 * Application de los tests instrumentales: Koin con los mismos módulos que la
 * app, pero sin inicializar Places (Google Maps) ni depender de su API key.
 *
 * Para usar red o base de datos falsas en un test, reemplaza los módulos con
 * `loadKoinModules(module { single<IDataNetwork> { FakeDataNetwork() } })`
 * (Koin permite sobrescribir definiciones).
 */
class TestApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@TestApplication)
            modules(viewModelModule)
        }
    }
}
