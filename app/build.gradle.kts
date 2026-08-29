import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val alphaSigningPropertiesFile = rootProject.file("keystore.properties")
val alphaSigningProperties = Properties().apply {
    if (alphaSigningPropertiesFile.isFile) {
        alphaSigningPropertiesFile.inputStream().use(::load)
    }
}
val alphaSigningPropertyNames = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
val missingAlphaSigningProperties = alphaSigningPropertyNames.filter {
    alphaSigningProperties.getProperty(it).isNullOrBlank()
}
val alphaSigningConfigured = alphaSigningPropertiesFile.isFile &&
    missingAlphaSigningProperties.isEmpty()

android {
    namespace = "com.uplock.alarm"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.uplock.alarm"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0-alpha.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        if (alphaSigningConfigured) {
            getByName("debug") {
                storeFile = rootProject.file(alphaSigningProperties.getProperty("storeFile"))
                storePassword = alphaSigningProperties.getProperty("storePassword")
                keyAlias = alphaSigningProperties.getProperty("keyAlias")
                keyPassword = alphaSigningProperties.getProperty("keyPassword")
            }
            create("alpha") {
                storeFile = rootProject.file(alphaSigningProperties.getProperty("storeFile"))
                storePassword = alphaSigningProperties.getProperty("storePassword")
                keyAlias = alphaSigningProperties.getProperty("keyAlias")
                keyPassword = alphaSigningProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            signingConfig = signingConfigs.findByName("alpha")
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
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
    lint {
        baseline = file("lint-baseline.xml")
        abortOnError = true
        warningsAsErrors = true
        // Online "latest version" results change without a repository change. Dependency upgrades
        // are isolated, reviewed changes tracked by Dependabot and TECH_DEBT rather than a build gate.
        disable += "GradleDependency"
    }
}

val verifyAlphaSigningConfiguration by tasks.registering {
    group = "verification"
    description = "Fails release packaging unless the stable sideload signing key is configured."

    doLast {
        check(alphaSigningPropertiesFile.isFile) {
            "Missing keystore.properties. Copy keystore.properties.example and configure the stable alpha key."
        }
        check(missingAlphaSigningProperties.isEmpty()) {
            "Missing alpha signing properties: ${missingAlphaSigningProperties.joinToString()}"
        }
        val configuredStore = rootProject.file(alphaSigningProperties.getProperty("storeFile"))
        check(configuredStore.isFile) {
            "Configured alpha signing key does not exist: $configuredStore"
        }
    }
}

tasks.matching { it.name == "packageRelease" || it.name == "assembleRelease" }.configureEach {
    dependsOn(verifyAlphaSigningConfiguration)
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    implementation("androidx.camera:camera-core:1.4.1")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
    implementation("com.google.zxing:core:3.5.3")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")

    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:core-ktx:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
}

tasks.register("verifyMergedManifestPolicy") {
    group = "verification"
    description = "Checks permissions in the final debug manifest after dependency merging."
    dependsOn("processDebugMainManifest")

    doLast {
        val mergedManifest = layout.buildDirectory.file(
            "intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml"
        ).get().asFile
        check(mergedManifest.isFile) { "Merged debug manifest was not generated: $mergedManifest" }

        val manifest = mergedManifest.readText()
        val forbiddenPermissions = listOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE"
        )
        val presentPermissions = forbiddenPermissions.filter { it in manifest }
        check(presentPermissions.isEmpty()) {
            "Offline policy violation in merged manifest: ${presentPermissions.joinToString()}"
        }
        check("android:usesCleartextTraffic=\"true\"" !in manifest) {
            "Cleartext traffic must never be enabled in the merged manifest."
        }
    }
}

tasks.register("verifyReleaseMergedManifestPolicy") {
    group = "verification"
    description = "Checks permissions in the final release manifest after dependency merging."
    dependsOn("processReleaseMainManifest")

    doLast {
        val mergedManifest = layout.buildDirectory.file(
            "intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml"
        ).get().asFile
        check(mergedManifest.isFile) { "Merged release manifest was not generated: $mergedManifest" }

        val manifest = mergedManifest.readText()
        val forbiddenPermissions = listOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE"
        )
        val presentPermissions = forbiddenPermissions.filter { it in manifest }
        check(presentPermissions.isEmpty()) {
            "Offline policy violation in merged release manifest: ${presentPermissions.joinToString()}"
        }
        check("android:usesCleartextTraffic=\"true\"" !in manifest) {
            "Cleartext traffic must never be enabled in the merged release manifest."
        }
    }
}
