plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android { namespace="com.speac.vpn"; compileSdk=35
 defaultConfig { applicationId="com.speac.vpn"; minSdk=29; targetSdk=35; versionCode=1; versionName="0.1"; ndk { abiFilters+="arm64-v8a" } }
 compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget="17" }; buildFeatures { compose=true } }
dependencies { implementation(files("libs/core.aar")); implementation("androidx.activity:activity-compose:1.9.3")
 implementation(platform("androidx.compose:compose-bom:2024.12.01")); implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.material:material-icons-extended"); implementation("com.google.android.gms:play-services-code-scanner:16.1.0") }
