// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    // Hilt eklentisini tanıt, asıl uygulamayı app modülü yapar
    alias(libs.plugins.hilt) apply false
    // KSP eklentisini tanıt, app modülünde kullanılacak
    alias(libs.plugins.ksp) apply false
    // Firebase bağlantı eklentisini tanıt, app modülünde kullanılacak
    alias(libs.plugins.google.services) apply false
    // Serialization eklentisini tanıt, app modülünde kullanılacak
    alias(libs.plugins.kotlin.serialization) apply false
}
