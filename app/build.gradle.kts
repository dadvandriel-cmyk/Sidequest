plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android {
    namespace = "com.korv.sidequest"
    compileSdk = 35
    defaultConfig { applicationId = "com.korv.sidequest"; minSdk = 26; targetSdk = 35; versionCode = 12; versionName = "0.2.1"; testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
    val signingPath = System.getenv("SIDEQUEST_KEYSTORE")
    if (!signingPath.isNullOrBlank()) {
        signingConfigs.getByName("debug") {
            storeFile = file(signingPath)
            storePassword = requireNotNull(System.getenv("SIDEQUEST_STORE_PASSWORD"))
            keyAlias = requireNotNull(System.getenv("SIDEQUEST_KEY_ALIAS"))
            keyPassword = requireNotNull(System.getenv("SIDEQUEST_KEY_PASSWORD"))
        }
    }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
}
