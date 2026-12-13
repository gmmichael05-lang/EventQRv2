import java.net.URI
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Names the built files after the project (EventQRv2-debug.apk) instead of the module folder.
base {
    archivesName.set("EventQRv2")
}

val local = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

// Debug builds talk to this computer. 10.0.2.2 is this computer as seen from the emulator; for a phone on the
// same Wi-Fi, set eventqr.baseUrl=http://<this computer's address>:8080/ in local.properties.
val debugBaseUrl: String = local.getProperty("eventqr.baseUrl", "http://10.0.2.2:8080/")

/** Allows plain HTTP in debug builds only, and only to the emulator's host and the debug backend's address. */
abstract class DebugNetworkConfig : DefaultTask() {
    @get:Input abstract val hosts: ListProperty<String>
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction
    fun write() {
        val domains = hosts.get().filter { it.matches(Regex("[A-Za-z0-9.-]+")) }.distinct()
            .joinToString("\n") { "        <domain>$it</domain>" }
        val file = outputDir.get().file("xml/network_security_debug.xml").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |<?xml version="1.0" encoding="utf-8"?>
            |<!-- Generated for debug builds: plain HTTP to this computer only. Everything else needs HTTPS. -->
            |<network-security-config>
            |    <domain-config cleartextTrafficPermitted="true">
            |$domains
            |    </domain-config>
            |</network-security-config>
            |""".trimMargin()
        )
    }
}

val debugNetworkConfig = tasks.register<DebugNetworkConfig>("debugNetworkConfig") {
    hosts.set(listOf("10.0.2.2", "localhost", "127.0.0.1", URI(debugBaseUrl).host.orEmpty()))
    outputDir.set(layout.buildDirectory.dir("generated/debugNetworkConfig/res"))
}

android {
    namespace = "com.eventqr.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.eventqr.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        debug {
            buildConfigField("String", "BASE_URL", "\"$debugBaseUrl\"")
        }
        release {
            isMinifyEnabled = false
            // Set eventqr.releaseUrl in local.properties to the HTTPS address of the backend.
            buildConfigField("String", "BASE_URL", "\"${local.getProperty("eventqr.releaseUrl", "https://invalid.example/")}\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions.unitTests.isReturnDefaultValues = true
    // Robolectric renders the Android Studio previews in a unit test, so a broken preview fails the build.
    testOptions.unitTests.isIncludeAndroidResources = true
}

androidComponents {
    onVariants(selector().withBuildType("debug")) { variant ->
        variant.sources.res?.addGeneratedSourceDirectory(debugNetworkConfig, DebugNetworkConfig::outputDir)
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.runtime)
    implementation(libs.navigation.compose)
    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    implementation(libs.okhttp)
    implementation(libs.serialization.json)
    implementation(libs.coroutines.android)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.mlkit.barcode)
    implementation(libs.zxing.core)
    debugImplementation(libs.compose.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test)
    testImplementation(libs.robolectric)
}
