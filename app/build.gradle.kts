plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // Hilt'i bu modülde etkinleştir
    alias(libs.plugins.hilt)
    // Hilt'in kod üretmesi için KSP'yi etkinleştir
    alias(libs.plugins.ksp)
    // google-services.json dosyasını okuyup uygulamayı Firebase'e bağla
    alias(libs.plugins.google.services)
    // @Serializable sınıfları (navigasyon rotaları) için derleyici desteği
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.rabis.yakamoz"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.rabis.yakamoz"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    // Açılış ekranı (Android 8 ve üstünde aynı görünüm)
    implementation(libs.androidx.core.splashscreen)
    // WorkManager (uygulama kapalıyken dürtme kontrolü)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // Compose ekranlarında ViewModel kullanımı
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // Flow'u ekranın yaşam döngüsüne uygun şekilde dinleme
    implementation(libs.androidx.lifecycle.runtime.compose)
    // Hilt bağımlılık enjeksiyonu
    implementation(libs.hilt.android)
    // Hilt'in kod üreticisi, KSP ile derleme sırasında çalışır
    ksp(libs.hilt.compiler)
    // Compose ekranında hiltViewModel() kullanımı
    implementation(libs.androidx.hilt.navigation.compose)
    // Ekranlar arası geçiş
    implementation(libs.androidx.navigation.compose)
    // Tema seçimi gibi yerel ayarların saklanması
    implementation(libs.androidx.datastore.preferences)
    // Firebase kütüphanelerinin uyumlu sürümlerini BoM üzerinden al
    implementation(platform(libs.firebase.bom))
    // Firebase giriş ve kayıt
    implementation(libs.firebase.auth)
    // Firestore veritabanı
    implementation(libs.firebase.firestore)
    // Firebase işlemlerini .await() ile bekleme
    implementation(libs.kotlinx.coroutines.play.services)
    // Tip güvenli navigasyon rotaları için JSON serileştirme
    implementation(libs.kotlinx.serialization.json)
    // Google ile giriş: Android'in Credential Manager sistemi
    implementation(libs.androidx.credentials)
    // Credential Manager'ın eski Android sürümlerinde Play Hizmetleri ile çalışması
    implementation(libs.androidx.credentials.play.services.auth)
    // Google hesabından kimlik jetonu almak için gereken sınıflar
    implementation(libs.googleid)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}