# Mobil Ajanda

Tek kullanıcılı, tamamen çevrimdışı Android iş defteri. Kullanıcı arayüzü Türkçe, para birimi TL'dir.

## Teknik temel

- Kotlin + Jetpack Compose
- Room / SQLite (SQLCipher yok)
- Kuruş cinsinden `Long` para modeli
- `applicationId`: `com.hackidim.mobilajanda`
- Her ana değişiklikte GitHub Actions test ve APK derlemesi

## Geliştirme

GitHub Actions, Gradle 8.11.1 ve JDK 17 ile derler. Android SDK, GitHub `ubuntu-latest` runner üzerinde kurulur.

```bash
gradle testDebugUnitTest assembleDebug
```

## İmzalı Release

İmzalı APK yayınlamak için repo Actions secrets gerekir: `ANDROID_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Bu anahtarlar güvenli secret deposunda tutulmalıdır; repoya keystore/parola commit edilmez. Secret'lar yoksa CI debug APK artifact üretir fakat güncellenebilir Release APK yayınlamaz.

## Yol haritası

1. İş defteri, taşeron ve malzeme
2. Çift yönlü yevmiye ve raporlar
3. Ayarlar, yedekleme/geri yükleme, tema, PIN, motion ve seçilmiş ikon

Tüm kararlar ve veri modeli `docs/Mobil_Ajanda_Tasarim_Dokumani.md` içindedir.