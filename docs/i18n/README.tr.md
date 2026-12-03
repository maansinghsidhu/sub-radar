# SubRadar (`io.appfactory.subradar`)

**Banka girişi gerektirmeyen, harcama hızı analizli çevrimdışı abonelik, ücretsiz deneme ve yinelenen fatura radarı.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

SubRadar, Kotlin ve Jetpack Compose ile geliştirilmiş, **Swiss Editorial Finance & Mint-Ink Ledger** arayüzüne sahip açık kaynaklı ve gizlilik odaklı bir Android abonelik takipçisi ve yinelenen fatura yöneticisidir. Banka hesabı bağlamadan veya finansal kayıtları yüklemeden sınırsız aboneliği takip edin, ücretsiz denemeleri ücretlendirilmeden önce yakalayın, yabancı para birimlerini çevrimdışı dönüştürün ve yıllık tasarrufları inceleyin.

---

## Gizlilik ve Çevrimdışı Güvencesi

- **Sıfır Banka Girişi**: Asla Plaid, bankacılık kimlik bilgileri veya e-posta kutusu tarama erişimi istemez.
- **FOSS Sürümünde Sıfır İnternet İzni**: `foss` sürümü sıfır analiz, sıfır çökme izleyici ve sıfır Google Play Hizmetleri ile %100 çevrimdışı çalışır.
- **Cihaz İçi Kalıcılık**: Abonelikler, fiyat artışı geçmişi, ödeme günlükleri ve hane kişi paylaşımları yerel olarak Room SQLite ve DataStore Preferences içinde saklanır.

---

## Ücretsiz vs Pro Özellikleri

SubRadar, tüm Pro zeka araçlarını anında keşfedip test etmenizi sağlayan yerleşik bir **`Ücretsiz ↔ Pro Önizleme Modu`**nu doğrudan **Ayarlar** içinde sunar.

| Özellik | Ücretsiz Katman | Pro (Önizleme Modu ile) |
| :--- | :---: | :---: |
| Sınırsız çevrimdışı abonelik, fatura ve ücretsiz deneme | Evet | Evet |
| Aylık ve yıllık harcama göstergeleri + kategori dağılım çubuğu | Evet | Evet |
| 30 günlük yenileme takvimi şeridi + kaydırarak ödeme kaydı | Evet | Evet |
| Düzenlenebilir çevrimdışı FX kurlarıyla çoklu para birimi desteği | Evet | Evet |
| Yenileme öncesi ve deneme uyarıları (`Ödendi`, `24s Ertele`, `İptal Listesi`) | Evet | Evet |
| Jetpack Glance Ana Ekran Widget'ı ve Uygulama Kısayolları | Evet | Evet |
| CSV abonelik dışa aktarma | Evet | Evet |
| **What-If Yıllık Tasarruf Simülatörü** (iptal senaryoları + yıllık geçiş) | Önizleme | **Tam** |
| **Fiyat Artışı Geçmişi Takipçisi** (kümülatif enflasyon `%` rozetleriyle) | Özet sayısı | **Tam** |
| **Aile ve Ortak Plan Kişi Paylaşımı** (dönem hesaplaşma takibiyle) | — | **Tam** |
| **AES-256-GCM Şifreli Yerel Kasa** + **Yıllık Harcama PDF & CSV Raporları** | — | **Tam** |

---

## Dağıtım Sürümleri (`foss` vs `play`)

| Sürüm | Hedef Kanallar | Firebase / GMS / Bulut Eşitleme | Tekrarlanabilir Derleme |
| :--- | :--- | :--- | :--- |
| `foss` | F-Droid, IzzyOnDroid, GitHub Releases | Yok (%100 açık kaynak ve çevrimdışı) | `dependenciesInfo` çıkarılmış |
| `play` | Google Play | İsteğe bağlı Google/E-posta Girişi, Bulut Yedekleme & Eşitleme (`maani-apps`, `sub-radar-c4yr3`, `sub-radar` Firestore), yapılandırılmadığında yerel önizleme yedeği | R8 yayın küçültmeli |

---

## Kaynaktan Derleme

```bash
# Biçim kontrolü, statik analiz ve birim/Robolectric testlerini çalıştırın
./gradlew spotlessCheck detekt testFossDebugUnitTest

# %100 açık kaynak hata ayıklama veya yayın APK'sı derleyin
./gradlew assembleFossDebug
./gradlew assembleFossRelease

# Google Play yayın APK/AAB derleyin
./gradlew assemblePlayRelease
```

---

## Mimari Öne Çıkanlar

- **Saf Kotlin Alan Motoru** (`domain/engine/`): `RecurrenceEngine` (kayma olmadan aylık gün koruma, özel N-gün aralıkları), `CurrencyNormalizer`, `BurnRateAnalyzer`, `SavingsSimulatorEngine`, `PriceHikeAnalyzer`, `SeatSplitterEngine`, `RenewalAlertPlanner`, `VaultCryptoEngine` (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`) ve `BackupReportFormatter`.
- **Yerel Android Güçleri**:
  - `SubRadarWidget` (Jetpack Glance 7 günlük yenilemeler ve deneme uyarıları)
  - `RenewalNotificationHelper` + `RenewalActionReceiver` (`Ödendi` / `24s Ertele` / `İptal Kontrol Listesi`)
  - Statik başlatıcı kısayolları (`shortcuts.xml`: **Ücretsiz Deneme Ekle** ve **Abonelik Ekle**)

[Apache License 2.0](../../LICENSE) kapsamında lisanslanmıştır.
