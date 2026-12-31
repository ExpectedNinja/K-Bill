import java.time.Instant
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.kbill.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kbill.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 11
        versionName = "1.0.10"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val ksPropsFile = rootProject.file("keystore.properties")
            if (ksPropsFile.exists()) {
                val props = Properties().apply { ksPropsFile.inputStream().use { load(it) } }
                val ksFile = rootProject.file(props.getProperty("storeFile"))
                if (ksFile.exists()) {
                    signingConfig = signingConfigs.create("release") {
                        storeFile = ksFile
                        storePassword = props.getProperty("storePassword")
                        keyAlias = props.getProperty("keyAlias")
                        keyPassword = props.getProperty("keyPassword")
                    }
                }
            }
        }
        debug {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("net.sf.kxml:kxml2:2.3.0")
}

val copyDebugApkToRoot by tasks.registering {
    val srcApk = layout.buildDirectory.file("outputs/apk/debug/app-debug.apk")
    val destApk = file("${rootDir}/../K-Bill-debug.apk")
    val destManifest = file("${rootDir}/../latest.json")
    val vCode = android.defaultConfig.versionCode ?: 1
    val vName = android.defaultConfig.versionName ?: "1.0.0"
    doLast {
        val apkFile = srcApk.get().asFile
        apkFile.copyTo(destApk, overwrite = true)
        val nowIso = Instant.now().toString()
        destManifest.writeText(
            """
            {
              "available": true,
              "versionCode": $vCode,
              "versionName": "$vName",
              "fileSize": ${destApk.length()},
              "updatedAt": "$nowIso",
              "apkUrl": "K-Bill-debug.apk"
            }
            """.trimIndent() + "\n"
        )
    }
}

val copyReleaseApkToRoot by tasks.registering {
    val srcApk = layout.buildDirectory.file("outputs/apk/release/app-release.apk")
    val destApk = file("${rootDir}/../K-Bill-release.apk")
    val destManifest = file("${rootDir}/../latest.json")
    val vCode = android.defaultConfig.versionCode ?: 1
    val vName = android.defaultConfig.versionName ?: "1.0.0"
    doLast {
        val apkFile = srcApk.get().asFile
        if (apkFile.exists()) {
            apkFile.copyTo(destApk, overwrite = true)
            val nowIso = Instant.now().toString()
            destManifest.writeText(
                """
                {
                  "available": true,
                  "versionCode": $vCode,
                  "versionName": "$vName",
                  "fileSize": ${destApk.length()},
                  "updatedAt": "$nowIso",
                  "apkUrl": "K-Bill-release.apk"
                }
                """.trimIndent() + "\n"
            )
        }
    }
}

afterEvaluate {
    tasks.named("assembleDebug").configure {
        finalizedBy(copyDebugApkToRoot)
    }
    tasks.named("assembleRelease").configure {
        finalizedBy(copyReleaseApkToRoot)
    }
}
