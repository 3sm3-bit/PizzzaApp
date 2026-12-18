import org.gradle.kotlin.dsl.implementation
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinx.serialization)
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}
val mapsApiKey: String = localProperties.getProperty("MAPS_API_KEY") ?: ""

kotlin {
    androidTarget {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }
    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.google.play.update)
            // Koin
            implementation(libs.koin.compose)
            implementation(libs.koin.android)
            implementation(libs.koin.compose.viewmodel)
            
            // Navigation
            implementation(libs.navigation.compose)
            
            // Icons
            implementation(libs.androidx.compose.material.icons.extended)

            // Google Maps
            implementation(libs.google.maps.compose)
            implementation(libs.play.services.maps)
            implementation(libs.play.services.location)
            implementation(libs.play.services.places)

            // Custom Library
            implementation(libs.tay.compose.library)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(project(":shared"))

            // New Modules
            implementation(project(":core:ui"))
            implementation(project(":core:navigation"))
            implementation(project(":feature:auth"))
            implementation(project(":feature:home"))
            implementation(project(":feature:cart"))
            implementation(project(":feature:orders"))
            implementation(project(":feature:monitoring"))
            implementation(project(":feature:info"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
        androidUnitTest.dependencies {
            implementation(libs.mockk)
            implementation(project(":core:testing"))
        }
    }
}

configure<com.android.build.api.dsl.ApplicationExtension> {
    namespace = "com.pizzza.pizzzaapp"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.pizzza.pizzzaapp"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 2
        versionName = "1.0.1"

        // Runner que arranca TestApplication (Koin sin Places) en los tests instrumentales.
        testInstrumentationRunner = "com.pizzza.pizzzaapp.PizzaTestRunner"

        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        resValue("string", "maps_api_key", mapsApiKey)
    }

    flavorDimensions += "environment"

    productFlavors {
        create("dev") {
            dimension = "environment"
            applicationIdSuffix = ".dev"
            resValue("string", "app_name", "Pizzzeria Dev")
        }
        create("pro") {
            dimension = "environment"
            resValue("string", "app_name", "Pizzzeria")
        }
    }

    signingConfigs {
        create("release") {
            // Valores en local.properties (no versionado) o variables de entorno para CI.
            fun signingValue(key: String): String? =
                localProperties.getProperty(key) ?: System.getenv(key)
            storeFile = file(signingValue("RELEASE_STORE_FILE") ?: "../pizzza-app-key.jks")
            storePassword = signingValue("RELEASE_STORE_PASSWORD")
            keyAlias = signingValue("RELEASE_KEY_ALIAS") ?: "pizzza-alias"
            keyPassword = signingValue("RELEASE_KEY_PASSWORD")
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            // Licencias duplicadas de JUnit 5 (vienen con MockK en los tests instrumentales).
            excludes += "/META-INF/LICENSE*.md"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        getByName("debug") {
            isDebuggable = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        buildConfig = true
        resValues = true
        compose = true
    }
}

androidComponents {
    onVariants { variant ->
        val flavor = variant.flavorName ?: ""
        val buildType = variant.buildType ?: ""
        variant.outputs.forEach { output ->
            if (output is com.android.build.api.variant.impl.VariantOutputImpl) {
                output.outputFileName.set("pizzeria-$flavor-$buildType.apk")
            }
        }
    }
}

dependencies {
    debugImplementation(libs.compose.uiTooling)

    // Testing Android
    androidTestImplementation(libs.androidx.testExt.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    androidTestImplementation(libs.androidx.test.runner)
    // androidx.test (espresso/ext-junit) pide versiones más nuevas que las que resuelve la app;
    // Gradle exige que coincidan con el runtime de la app, así que se suben solo en debug.
    debugImplementation("androidx.concurrent:concurrent-futures:1.2.0")
    debugImplementation("com.google.errorprone:error_prone_annotations:2.30.0")
    androidTestImplementation(libs.koin.test.junit4)
    androidTestImplementation(libs.navigation.testing)
    androidTestImplementation(project(":core:testing"))
}
