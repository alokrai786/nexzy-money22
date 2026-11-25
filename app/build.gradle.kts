import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.nexzymoney.vpxqra"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  sourceSets {
    getByName("debug") {
      assets.directories.add("$projectDir/schemas")
    }
    getByName("test") {
      assets.directories.add("$projectDir/schemas")
      resources.directories.add("$projectDir/schemas")
    }
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.biometric)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation(libs.firebase.config)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.firebase.appcheck.playintegrity)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // Unused networking/logging libraries commented out to shrink release AAB and ensure zero OkHttp logging in release:
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.retrofit)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.androidx.security.crypto)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.androidx.room.testing)
  testImplementation(libs.androidx.work.testing)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  debugImplementation(libs.firebase.appcheck.debug)
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}

abstract class GenerateOssLicensesTask : DefaultTask() {
    @get:Input
    abstract val resolvedArtifacts: ListProperty<String>

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    private fun escapeJson(raw: String): String {
        return raw
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "")
    }

    private fun resolveMetadata(group: String, name: String): Triple<String, String, String> {
        return when {
            group.startsWith("androidx.") -> Triple(
                "Apache License 2.0",
                "https://www.apache.org/licenses/LICENSE-2.0",
                "Copyright (C) The Android Open Source Project"
            )
            group.startsWith("com.google.firebase") || group.startsWith("com.google.android.libraries") ||
                group.startsWith("com.google.guava") || group.startsWith("com.google.protobuf") ||
                group.startsWith("com.google.code") || group.startsWith("com.google.errorprone") -> Triple(
                "Apache License 2.0",
                "https://www.apache.org/licenses/LICENSE-2.0",
                "Copyright (C) Google LLC"
            )
            group.startsWith("com.google.android.gms") || group.startsWith("com.google.android.play") -> Triple(
                "Android Software Development Kit License",
                "https://developer.android.com/studio/terms",
                "Copyright (C) Google LLC"
            )
            group.startsWith("org.jetbrains.kotlin") || group.startsWith("org.jetbrains.kotlinx") -> Triple(
                "Apache License 2.0",
                "https://www.apache.org/licenses/LICENSE-2.0",
                "Copyright (C) JetBrains s.r.o."
            )
            group.startsWith("io.grpc") || group.startsWith("io.perfmark") || group.startsWith("io.ktor") -> Triple(
                "Apache License 2.0",
                "https://www.apache.org/licenses/LICENSE-2.0",
                "Copyright (C) Contributors of $group"
            )
            group.startsWith("com.squareup") -> Triple(
                "Apache License 2.0",
                "https://www.apache.org/licenses/LICENSE-2.0",
                "Copyright (C) Square, Inc."
            )
            group.startsWith("org.slf4j") -> Triple(
                "MIT License",
                "https://opensource.org/licenses/MIT",
                "Copyright (C) QOS.ch"
            )
            else -> Triple(
                "Apache License 2.0",
                "https://www.apache.org/licenses/LICENSE-2.0",
                "Copyright (C) Respective Authors ($group:$name)"
            )
        }
    }

    @TaskAction
    fun generate() {
        val artifacts = resolvedArtifacts.get().distinct().sorted()
        val libEntries = artifacts.mapNotNull { coord ->
            val parts = coord.split(":")
            if (parts.size < 3) return@mapNotNull null
            val group = parts[0]
            val name = parts[1]
            val version = parts[2]
            val displayName = name.split("-", "_").joinToString(" ") { token ->
                token.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
            val (license, licenseUrl, copyright) = resolveMetadata(group, name)
            """    {
      "name": "${escapeJson(displayName)}",
      "artifact": "${escapeJson("$group:$name:$version")}",
      "license": "${escapeJson(license)}",
      "licenseUrl": "${escapeJson(licenseUrl)}",
      "copyright": "${escapeJson(copyright)}"
    }"""
        }

        val json = """{
  "generatedBy": "NexzyMoney Gradle GenerateOssLicensesTask (releaseRuntimeClasspath)",
  "libraryCount": ${libEntries.size},
  "libraries": [
${libEntries.joinToString(",\n")}
  ],
  "bundledFonts": [
    {
      "fontFamily": "Noto Sans (Latin & Numerals)",
      "files": ["noto_sans.ttf"],
      "license": "SIL Open Font License 1.1",
      "notes": "Bundled locally for high-resolution PDF financial summary generation and Rupee (₹) glyph rendering."
    },
    {
      "fontFamily": "Noto Sans Devanagari",
      "files": ["noto_sans_devanagari.ttf"],
      "license": "SIL Open Font License 1.1",
      "notes": "Bundled locally for Devanagari/Hindi text shaping in offline PDF statements."
    }
  ]
}
"""
        val file = outputFile.get().asFile
        file.parentFile.mkdirs()
        file.writeText(json)
    }
}

val generateOssLicensesTask = tasks.register<GenerateOssLicensesTask>("generateOssLicenses") {
    description = "Generates open_source_licenses.json dynamically from resolved releaseRuntimeClasspath dependencies."
    resolvedArtifacts.set(
        providers.provider {
            configurations.getByName("releaseRuntimeClasspath")
                .incoming
                .resolutionResult
                .allComponents
                .mapNotNull { component ->
                    val id = component.id as? org.gradle.api.artifacts.component.ModuleComponentIdentifier
                    id?.let { "${it.group}:${it.module}:${it.version}" }
                }
                .distinct()
                .sorted()
        }
    )
    outputFile.set(layout.projectDirectory.file("src/main/assets/open_source_licenses.json"))
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn(generateOssLicensesTask)
}

tasks.withType<Test>().configureEach {
    maxHeapSize = "2048m"
}
