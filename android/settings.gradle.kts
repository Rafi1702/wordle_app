pluginManagement {
    val flutterPluginVersion = "1.0.0"
    val agpVersion = "9.3.1"
    val kotlinVersion = "1.9.24"

    val flutterSdkPath = run {
        val properties = java.util.Properties()
        val localPropertiesFile = settings.rootDir.resolve("local.properties")
        if (localPropertiesFile.exists()) {
            java.io.FileInputStream(localPropertiesFile).use { stream ->
                properties.load(stream)
            }
        }
        val sdkPath = properties.getProperty("flutter.sdk")
        requireNotNull(sdkPath) { "flutter.sdk not set in local.properties" }
        sdkPath
    }

    includeBuild("$flutterSdkPath/packages/flutter_tools/gradle")

    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }

    plugins {
        id("dev.flutter.flutter-plugin-loader") version flutterPluginVersion
        id("com.android.application") version agpVersion
        id("org.jetbrains.kotlin.android") version kotlinVersion
    }
}

plugins {
    id("dev.flutter.flutter-plugin-loader")
    id("com.android.application") apply false
    id("org.jetbrains.kotlin.android") apply false
}

include(":app")
