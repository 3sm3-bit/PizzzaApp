package com.pizzza.pizzzaapp

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

/**
 * Runner de los tests instrumentales: arranca [TestApplication] en lugar de
 * PizzaApplication. Configurado en composeApp/build.gradle.kts
 * (testInstrumentationRunner).
 */
class PizzaTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader?, className: String?, context: Context?): Application =
        super.newApplication(cl, TestApplication::class.java.name, context)
}
