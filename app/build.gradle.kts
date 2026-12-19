import java.io.File
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

fun loadRetiSigningProps(): Map<String, String> {
    val envPath = System.getenv("RETI_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
    val envPass = System.getenv("RETI_KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
    val envAlias = System.getenv("RETI_KEY_ALIAS")?.takeIf { it.isNotBlank() }
    val envKeyPass = System.getenv("RETI_KEY_PASSWORD")?.takeIf { it.isNotBlank() }
    if (envPath != null && envPass != null && envAlias != null && envKeyPass != null && File(envPath).isFile) {
        return mapOf(
            "path" to envPath,
            "storePassword" to envPass,
            "keyAlias" to envAlias,
            "keyPassword" to envKeyPass,
        )
    }
    val localEnvFile = File(System.getProperty("user.home"), ".config/reti/keystore.env")
    if (localEnvFile.isFile) {
        val props = Properties().apply { localEnvFile.inputStream().use(::load) }
        val p = props.getProperty("RETI_KEYSTORE_PATH")
        val sp = props.getProperty("RETI_KEYSTORE_PASSWORD")
        val al = props.getProperty("RETI_KEY_ALIAS")
        val kp = props.getProperty("RETI_KEY_PASSWORD")
        if (!p.isNullOrBlank() && !sp.isNullOrBlank() && !al.isNullOrBlank() && !kp.isNullOrBlank() && File(p).isFile) {
            return mapOf("path" to p, "storePassword" to sp, "keyAlias" to al, "keyPassword" to kp)
        }
    }
    return emptyMap()
}

val retiSigning = loadRetiSigningProps()

android {
    namespace = "com.reti.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.reti.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 7
        versionName = "1.0.1"
    }

    signingConfigs {
        if (retiSigning.isNotEmpty()) {
            create("reti") {
                storeFile = File(retiSigning.getValue("path"))
                storePassword = retiSigning.getValue("storePassword")
                keyAlias = retiSigning.getValue("keyAlias")
                keyPassword = retiSigning.getValue("keyPassword")
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }

    buildTypes {
        debug {
            if (retiSigning.isNotEmpty()) {
                signingConfig = signingConfigs.getByName("reti")
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = if (retiSigning.isNotEmpty()) {
                signingConfigs.getByName("reti")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = false
        }
    }

    applicationVariants.all {
        val variant = this
        outputs
            .map { it as com.android.build.gradle.internal.api.BaseVariantOutputImpl }
            .forEach { output ->
                val abi = output.getFilter(com.android.build.OutputFile.ABI)?.let { "-$it" } ?: ""
                val suffix = if (variant.buildType.name == "debug") "-debug" else ""
                output.outputFileName = "reti-v${variant.versionName}${abi}${suffix}.apk"
            }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.32.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("com.microsoft.onnxruntime:onnxruntime:1.32.0")
}
