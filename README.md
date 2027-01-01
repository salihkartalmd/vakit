<div align="center">

# Vakit

**Günlük namaz ve kaza takibi için Liquid Glass estetiğinde yerel Android uygulaması.**

[![Platform](https://img.shields.io/badge/Platform-Android%2012%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Liquid%20Glass-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Version](https://img.shields.io/badge/S%C3%BCr%C3%BCm-v1.4.0-147A58?style=flat-square)](https://github.com/salihkartalmd/vakit/releases)

*Altı vakit için yaşayan gökyüzü kartları, dokunmaya duyarlı 3B kaydırma fiziği, haftalık/aylık/yıllık özetler, otomatik senkronize kaza havuzu ve tamamen çevrimdışı, reklamsız bir deneyim.*

</div>

---

## Ekran Görüntüleri

<div align="center">

| Bugün · Açık | Bugün · Koyu | Özet · Açık | Özet · Koyu |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/today-light.png" width="190" alt="Bugün ekranı (Açık tema)"/> | <img src="docs/screenshots/today-dark.png" width="190" alt="Bugün ekranı (Koyu tema)"/> | <img src="docs/screenshots/summary-light.png" width="190" alt="Özet ekranı (Açık tema)"/> | <img src="docs/screenshots/summary-dark.png" width="190" alt="Özet ekranı (Koyu tema)"/> |

| Kaza Havuzu · Açık | Kaza Havuzu · Koyu | Geçmiş Kaza Hesaplayıcı | Ayarlar · Açık |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/qaza-light.png" width="190" alt="Kaza Havuzu (Açık tema)"/> | <img src="docs/screenshots/qaza-dark.png" width="190" alt="Kaza Havuzu (Koyu tema)"/> | <img src="docs/screenshots/calculator-sheet.png" width="190" alt="Geçmiş Kaza Hesaplayıcı"/> | <img src="docs/screenshots/settings-light.png" width="190" alt="Ayarlar (Açık tema)"/> |

</div>

---

## Öne Çıkan Özellikler

### Yaşayan Gökyüzü Kartları & Akıcı Kaydırma Fiziği
- **6 Vakit Tam Kapsam:** Sabah, Öğle, İkindi, Akşam, Yatsı ve Vitir — açık modda canlı pastel illüstrasyonlar, koyu modda gece parıltılı ayrı animasyonlu Canvas gökyüzü sahneleriyle.
- **Doğal 3B Dokunma Fiziği:** Tutma noktasına göre eğilen kart perspektifi, hıza duyarlı fırlatma (fling) eşiği ve yumuşak geri dönüş yayları.
- **Tek Hareketle İşaretleme:** Sağa kaydırarak **Kılındı**, sola kaydırarak **Kaza** olarak işaretle; üst araç çubuğundaki cam **Geri Al** butonuyla anında geri dön veya geçmiş günlere geçip istediğin vakti düzenle.

### Haftalık, Aylık ve Yıllık Özet
- **3 Dönem Görünümü & Hızlı Geçiş:** **Haftalık** 7×6 yığılı sütun grafiği, **Aylık** 7 sütunlu ısı haritası takvimi ve **Yıllık** 12 aylık performans çubukları. Yıllık görünümde bir aya dokunarak o aya, haftalık/aylık görünümde bir güne dokunarak doğrudan Bugün ekranında o güne atla.
- **Vakit Bazlı Performans & Seriler:** Seçili dönem için dairesel kılınma oranı halkası, 6 vaktin ayrı ayrı kılınma oranları, kesintisiz 6/6 **Güncel Seri** ve **En Uzun Seri** takibi.

### Atomik Kaza Havuzu & Geçmiş Kaza Hesaplayıcı
- **Otomatik Senkronizasyon:** Günlük akışta kaza olarak işaretlenen vakitler anında Kaza Havuzu'na yansır; geri alındığında veya güncellendiğinde havuz tek bir atomik durum indirgeyicisi (`VakitReducer`) üzerinden tutarlı kalır.
- **Hızlı Düşüm:** Vakit bazlı tek dokunuşla **`-1 Kıldım`**, tam gün tamamladığında **`1 Gün Düş`** ve üst araç çubuğundan anlık geri alma desteği.
- **Çok Modlu Hesaplayıcı:** Süre (yıl/ay/gün), tarih aralığı (etkileşimli takvim seçici) veya vakit bazlı manuel giriş; tahmini kılınan oran kaydırıcısı ve mevcut havuza ekleme / değiştirme seçenekleriyle.

### Gerçek Liquid Glass Tasarım Dili
- **Glasmio Üzerine Kurulu Arayüz:** Optik kırılma (refraction), progressive edge blur, `ContinuousRoundedRectangle` (squircle) geometri, sürüklenebilir cam alt sekme çubuğu (yatayda sağ kenarda dikey cam menü), sıcak `RenderNode` sekme geçişleri, gruplu listeler, cam anahtarlar ve kompakt saat/tarih seçiciler.
- **Açık, Koyu ve Sistem Teması:** Tüm yüzeylerde yüksek kontrastlı gündüz ve gece paletleri; hem dikey hem yatay yerleşime uyumlu.

### Gizlilik Öncelikli & Tamamen Yerel
- **Sıfır Hesap, Sıfır Takip, Sıfır Reklam:** İnternet izni gerektirmez. Tüm günlük kayıtlar ve kaza verileri yalnızca cihazda (`DataStore Preferences` + JSON) tutulur.
- **Akıllı Akşam Hatırlatması:** `AlarmManager` tabanlı güvenilir günlük bildirim; günün tüm vakitleri tamamlandıysa sessiz kalma ve ayarlardan anlık test bildirimi desteği.

---

## Teknoloji Yığını

| Katman | Teknoloji |
| :--- | :--- |
| **Dil & Platform** | Kotlin 2.4, Android 12+ (`minSdk 31`, `targetSdk 37`) |
| **Arayüz & Cam Motoru** | Jetpack Compose, [Glasmio](https://github.com/NEORUAA/Glasmio) (`glasmio-scaffold`, `glasmio-preference`) |
| **Durum & Kalıcılık** | UDF / `StateFlow`, Atomik `VakitReducer`, AndroidX DataStore, `kotlinx.serialization` |
| **Bildirimler** | `AlarmManager` (`setAndAllowWhileIdle`) + `BOOT_COMPLETED` / `TIME_CHANGED` zamanlayıcı |
| **Derleme & Optimizasyon** | Gradle 9.6, AGP 9.4, R8 tam kod/kaynak küçültme |

---

## Kurulum ve Derleme

### Gereksinimler
- **JDK 21**
- **Android SDK 37.1** (`platforms;android-37.1`, `build-tools;37.0.0`)
- Android 12 (API 31) veya üzeri bir cihaz / emülatör

### Kaynak Koddan Derleme

```bash
git clone https://github.com/salihkartalmd/vakit.git
cd vakit

# Birim testlerini çalıştır
./gradlew testDebugUnitTest

# Debug APK derle
./gradlew assembleDebug

# Release APK derle (R8 optimizasyonlu)
./gradlew assembleRelease
```

> Release imzalama için proje köküne `keystore.properties` dosyası eklenmesi yeterlidir (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`).

---

## Proje Mimarisi

```text
app/src/main/kotlin/com/salihkartal/vakit/
├── MainActivity.kt               # Edge-to-edge kabuk, retained tab host & cam navigasyon
├── data/
│   ├── VakitModels.kt            # PrayerType, VakitState, QazaCalculator & VakitReducer
│   ├── VakitAnalytics.kt         # Haftalık/aylık/yıllık dönem özetleri ve 6/6 seri hesabı
│   └── VakitRepository.kt        # DataStore Preferences JSON kalıcılığı
├── notification/
│   ├── ReminderScheduler.kt      # Günlük alarm planlama ve bildirim kanalı
│   └── ReminderReceiver.kt       # Hatırlatma & yeniden başlatma alıcısı
└── ui/
    ├── VakitViewModel.kt         # Tek yönlü UI durumu ve geri alma yığını
    ├── components/               # Gökyüzü Canvas sanatı, cam navigasyon & rozetler
    ├── today/                    # 3B kart destesi fiziği ve Bugün akışı
    ├── summary/                  # Haftalık, aylık ve yıllık Özet ekranı
    ├── qaza/                     # Kaza Havuzu ve Geçmiş Kaza Hesaplayıcı sheet
    ├── settings/                 # Gruplu Ayarlar ekranı
    └── theme/                    # Glasmio tema, renk paletleri ve tipografi
```

---

<div align="center">

Sade, hızlı ve dikkat dağıtmayan bir günlük vakit deneyimi için tasarlandı.

</div>
