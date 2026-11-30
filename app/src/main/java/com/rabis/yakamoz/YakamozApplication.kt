package com.rabis.yakamoz

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

// Uygulama açıldığında ilk oluşturulan sınıf.
// @HiltAndroidApp işareti, Hilt'in tüm bağımlılık sistemini burada başlatmasını sağlar.
@HiltAndroidApp
// Android'in Application sınıfından türeyen, şimdilik içi boş uygulama sınıfımız
class YakamozApplication : Application()
