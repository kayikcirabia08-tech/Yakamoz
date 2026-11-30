// Dönüştürücüler (mapper) paketi.
// Firestore'dan gelen doküman sınıflarını domain modellerine, domain modellerini de Firestore'a yazılacak biçime çeviren fonksiyonlar burada durur.
// Örnek fonksiyonlar: UserDto.toDomain(), User.toDto().
// Böylece Firestore'daki alan adları değişse bile sadece burayı düzeltmek yeterli olur.
package com.rabis.yakamoz.data.mapper
