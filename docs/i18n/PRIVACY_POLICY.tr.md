# SubRadar — Gizlilik Politikası

**Son Güncelleme:** 2026-12-03 · **Paket Kimliği:** `io.appfactory.subradar`

> **Diller:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | **Türkçe** | [العربية](PRIVACY_POLICY.ar.md)

## 1. Sıfır Banka Girişi ve Önce Yerel Defter
SubRadar; aboneliklerinizi, deneme uyarılarınızı, ödeme günlüklerinizi, döviz kurlarınızı ve hane kişi paylaşımlarınızı Room SQLite ve DataStore Preferences kullanarak **%100 yerel olarak cihazınızda** saklar. SubRadar asla bankacılık kimlik bilgileri, Plaid belirteçleri veya e-posta gelen kutusu erişimi istemez.

## 2. Sıfır Reklam ve Sıfır İzleyici
SubRadar **hiçbir reklam SDK'sı**, **hiçbir davranış analitiği** ve **hiçbir üçüncü taraf izleme kütüphanesi** içermez.

## 3. Açık Kaynak Çevrimdışı Mod (`foss` Sürümü)
Açık kaynak `foss` derlemesi (F-Droid, IzzyOnDroid ve GitHub Releases üzerinden dağıtılır) **sıfır `INTERNET` izni** bildirir ve Google Play Hizmetleri veya Firebase SDK'ları içermez. Defteriniz ve dışa aktarımlarınız yalnızca cihazınızda kalır.

## 4. İsteğe Bağlı Bulut Eşitleme (`play` Sürümü)
Hesap girişi tamamen isteğe bağlıdır. Google Play sürümünde Google veya E-posta/Parola ile giriş yapmayı seçerseniz, defter yedeğiniz ve tercihleriniz SubRadar'ın izole Firebase kiracısı (`sub-radar-c4yr3`) ve adlandırılmış Firestore veritabanı (`sub-radar`) içinde özel kullanıcı kimliğiniz altında eşitlenir. **Ayarlar**'dan istediğiniz zaman tek dokunuşla çıkış yapabilir veya bulut hesabınızı ve eşitlenmiş yedeklerinizi kalıcı olarak silebilirsiniz.

## 5. Yerel Depolama Kontrolü ve Veri Taşınabilirliği
Verileriniz üzerinde her zaman tam kontrole sahipsiniz:
- Aboneliklerinizi veya yıllık harcama özetlerinizi doğrudan uygulamadan CSV, yazdırılabilir PDF veya **AES-256-GCM şifreli kasa** dosyaları olarak dışa aktarın.
- Önbelleğe alınmış dışa aktarma dosyalarını temizleyin veya tüm yerel abonelikleri tek dokunuşla silin.
- Bulut hesabınızı doğrudan **Ayarlar** içinde kalıcı olarak silin.

## 6. Bilgilendirici Finansal Tahminler
Harcama toplamları, çevrimdışı para birimi dönüşümleri ve What-If yıllık tasarruf simülasyonları, yapılandırdığınız abonelik tutarlarına ve kurlara dayanan bilgilendirici tahminlerdir. Şifreli kasa dosyalarının parolalarını ve yedeklerini saklamak sizin sorumluluğunuzdadır.
