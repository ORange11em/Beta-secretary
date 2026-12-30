plugins {
    id("com.android.application") version "8.7.3"
    id("org.jetbrains.kotlin.android") version "2.0.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
    id("com.google.devtools.ksp") version "2.0.21-1.0.28"
}
android {
    namespace = "app.beta"
    compileSdk = 35
    val ciRunNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
    val resolvedVersionCode = if (ciRunNumber != null && ciRunNumber > 0) 100 + ciRunNumber else 3
    val resolvedVersionName = if (ciRunNumber != null && ciRunNumber > 0) "0.4-dev.$ciRunNumber" else "0.3-dev"
    val ksFilePath = System.getenv("BETA_KEYSTORE_FILE")?.takeIf { it.isNotBlank() && file(it).exists() }
    val ksPassword = System.getenv("BETA_KEYSTORE_PASSWORD")
    val ksAlias = System.getenv("BETA_KEY_ALIAS")
    val ksKeyPassword = System.getenv("BETA_KEY_PASSWORD")
    val hasPersistentKey =
        ksFilePath != null &&
            !ksPassword.isNullOrBlank() &&
            !ksAlias.isNullOrBlank() &&
            !ksKeyPassword.isNullOrBlank()

    signingConfigs {
        if (hasPersistentKey) {
            create("betaPersistent") {
                storeFile = file(ksFilePath!!)
                storePassword = ksPassword
                keyAlias = ksAlias
                keyPassword = ksKeyPassword
            }
        }
    }
    val sharedSigning =
        if (hasPersistentKey) signingConfigs.getByName("betaPersistent")
        else signingConfigs.getByName("debug")

    defaultConfig {
        applicationId = "app.beta.secretary.dev"
        minSdk = 26
        targetSdk = 35
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    sourceSets.getByName("androidTest").assets.srcDir("src/test/resources")
    testOptions.unitTests.isIncludeAndroidResources = true
    buildTypes.getByName("debug") {
        signingConfig = sharedSigning
    }
    buildTypes.getByName("release") {
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro",
        )
        // Persistent CI signing key enables seamless in-place updates (ติดตั้งทับ) without uninstalling
        signingConfig = sharedSigning
    }
    buildTypes.create("connected") {
        initWith(buildTypes.getByName("release"))
        applicationIdSuffix = ".connected"
        signingConfig = sharedSigning
        matchingFallbacks += "release"
    }
    buildTypes.create("benchmark") {
        initWith(buildTypes.getByName("release"))
        applicationIdSuffix = ".bench3"
        signingConfig = sharedSigning
        matchingFallbacks += "release"
    }
    lint {
        disable +=
            setOf(
                "NullSafeMutableLiveData",
                "UnusedBoxWithConstraintsScope",
                "ModifierFactoryReturnType",
                "ModifierFactoryExtensionFunction",
                "ModifierFactoryUnreferencedReceiver",
                "ReturnFromAwaitPointerEventScope",
                "SuspiciousModifierThen",
                "AutoboxingStateCreation",
                "StateFlowValueCalledInComposition",
                "FrequentlyChangingValue",
                "FrequentlyChangedStateReadInComposition",
                "MutableCollectionMutableState",
                "RememberInComposition",
                "UnrememberedAnimatable",
                "UnrememberedMutableInteractionSource",
                "ObsoleteLintCustomCheck",
                "OldTargetApi",
                "AndroidGradlePluginVersion",
                "GradleDependency",
            )
    }
}
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
dependencies {
    val compose = platform("androidx.compose:compose-bom:2026.03.01")
    implementation(compose)
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.material3:material3:1.5.0-alpha12")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("dev.chrisbanes.haze:haze:1.1.1")
    implementation("nl.dionsegijn:konfetti-compose:2.0.5")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.2")
    implementation("com.rmtheis:tess-two:9.1.0")
    implementation("androidx.metrics:metrics-performance:1.0.0")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation(compose)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation(compose)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
