import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.wire)
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

fun readSecret(name: String): String {
    val envValue = System.getenv(name)?.trim().orEmpty()
    if (envValue.isNotEmpty()) return envValue

    val localPropsFile = rootProject.file("local.properties")
    if (localPropsFile.exists()) {
        val props = Properties()
        localPropsFile.inputStream().use { props.load(it) }
        val propValue = props.getProperty(name)?.trim().orEmpty()
        if (propValue.isNotEmpty()) return propValue
    }
    return ""
}

fun String.asBuildConfigString(): String {
    val escaped = replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\r", "")
        .replace("\n", "\\n")
    return "\"$escaped\""
}

val dynamicVersionCode = readSecret("APP_VERSION_CODE").toIntOrNull() ?: 1
val dynamicVersionName = readSecret("APP_VERSION_NAME").ifEmpty { "1.0.0" }
val updateRepoSlug = readSecret("UPDATE_REPO").ifEmpty { "ahmedtawfiqemam-a11y/Mido-Ai" }
val buildChangelog = readSecret("APP_CHANGELOG").ifEmpty {
    val notesFile = rootProject.file("RELEASE_NOTES.md")
    if (notesFile.exists()) notesFile.readText(Charsets.UTF_8).trim() else "تحسينات عامة وإصلاح أخطاء"
}

val keystorePath = readSecret("KEYSTORE_FILE")
val keystorePassword = readSecret("KEYSTORE_PASSWORD")
val keyAliasValue = readSecret("KEY_ALIAS")
val keyPasswordValue = readSecret("KEY_PASSWORD")
val hasReleaseSigning = keystorePath.isNotEmpty() &&
    file(keystorePath).exists() &&
    keystorePassword.isNotEmpty() &&
    keyAliasValue.isNotEmpty() &&
    keyPasswordValue.isNotEmpty()

android {
    namespace = "com.mido.ai"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mido.ai"
        minSdk = 26
        targetSdk = 28
        versionCode = dynamicVersionCode
        versionName = dynamicVersionName

        buildConfigField("String", "GROQ_API_KEY", readSecret("GROQ_API_KEY").asBuildConfigString())
        buildConfigField("String", "OPENROUTER_API_KEY", readSecret("OPENROUTER_API_KEY").asBuildConfigString())
        buildConfigField("String", "GEMINI_API_KEY", readSecret("GEMINI_API_KEY").asBuildConfigString())
        buildConfigField("String", "NVIDIA_API_KEY", readSecret("NVIDIA_API_KEY").asBuildConfigString())
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", readSecret("GOOGLE_WEB_CLIENT_ID").asBuildConfigString())
        buildConfigField("String", "UPDATE_REPO", updateRepoSlug.asBuildConfigString())
        buildConfigField("String", "BUILD_CHANGELOG", buildChangelog.asBuildConfigString())
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = keystorePassword
                keyAlias = keyAliasValue
                keyPassword = keyPasswordValue
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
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

    lint {
        disable += "ExpiredTargetSdkVersion"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.SF",
                "META-INF/*.DSA",
                "META-INF/*.RSA"
            )
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.pdfbox.android)
    implementation(libs.wire.runtime)
    implementation(libs.wire.grpc.client)

    debugImplementation(libs.androidx.ui.tooling)
}

wire {
    sourcePath {
        srcDir("src/main/proto")
    }
    kotlin {
        rpcRole = "client"
        rpcCallStyle = "suspending"
    }
}
