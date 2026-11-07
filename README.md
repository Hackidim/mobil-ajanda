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

İmzalı ve güncellenebilir APK için GitHub deposunda bir kez `ANDROID_SIGNING_CONFIG_B64` adlı Actions secret oluşturulmalıdır. Değer, anahtar yedeği olarak verilen `ANDROID_SIGNING_CONFIG_B64.txt` dosyasındaki tek satırdır. Keystore dosyası ve secret metni repoya commit edilmez; güvenli biçimde ayrı yedeklenmelidir. Secret eklenene kadar CI yalnızca debug APK artifact üretir, Releases'e imzalı APK yayınlamaz.

Aynı paket adı korunur ve `versionCode` her GitHub Actions çalışmasında otomatik artar.

## Yol haritası

1. İş defteri, taşeron ve malzeme
2. Çift yönlü yevmiye ve raporlar
3. Ayarlar, yedekleme/geri yükleme, tema, PIN, motion ve seçilmiş ikon

Tüm kararlar ve veri modeli `docs/Mobil_Ajanda_Tasarim_Dokumani.md` içindedir.