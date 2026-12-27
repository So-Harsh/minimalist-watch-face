plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android { namespace = "com.example.minimalistwatch"; compileSdk = 34
  defaultConfig { applicationId = "com.example.minimalistwatch"; minSdk = 30; targetSdk = 34; versionCode = 1; versionName = "1.0" }
  buildTypes { release { isMinifyEnabled = false; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro") } }
  compileOptions { sourceCompatibility = JavaVersion.VERSION_1_8; targetCompatibility = JavaVersion.VERSION_1_8 }
  kotlinOptions { jvmTarget = "1.8" }
}
dependencies { implementation("org.jetbrains.kotlin:kotlin-stdlib:1.9.20"); implementation("androidx.core:core-ktx:1.12.0"); implementation("androidx.wear.watchface:watchface:1.2.0"); implementation("androidx.wear.watchface:watchface-complications-data:1.2.0") }
