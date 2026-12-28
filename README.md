# Vardiya Özeti

WhatsApp'tan dışa aktarılan (`.txt` veya `.zip`) sohbetleri **Gemini Helium (`XHIGH`)** ile derinlemesine analiz eden; hangi günlerin iş olarak yazıldığını, hangilerinin hangi tarih-saatte iptal edildiğini ve iptal trendlerini **Wrapped hikâye kartları** ile **takvim ısı haritası** olarak sunan modern bir Android (Kotlin + Jetpack Compose) uygulaması.

---

## İndir (Hazır APK)

| Dosya | Sürüm | Paket Adı | Min / Hedef Android | Boyut |
| :--- | :--- | :--- | :--- | :--- |
| **[vardiya-ozeti-v1.0-debug.apk](./releases/vardiya-ozeti-v1.0-debug.apk)** | `1.0` (debug) | `com.aistudio.vardiyaozeti.kxmrqt` | Android 7.0 (API 24) / API 37 | ~21 MB |

- **SHA-256:** `4c9e58e12c7600a66d3369e449829f872ce29056c87a01b5245b1591dd56058f`

> **Not:** APK dosyası doğrudan bu depo içinde [`releases/vardiya-ozeti-v1.0-debug.apk`](./releases/vardiya-ozeti-v1.0-debug.apk) konumundadır. GitHub'a aktardığınızda bağlantı tek tıkla indirme bağlantısı olarak çalışır; ayrıca AI Studio üzerinden **APK/AAB** oluşturma menüsünü de kullanabilirsiniz.

### Kurulum Adımları (Android)
1. [`vardiya-ozeti-v1.0-debug.apk`](./releases/vardiya-ozeti-v1.0-debug.apk) dosyasını telefonunuza indirin.
2. Dosyaya dokunun. İlk kez APK yüklüyorsanız **Ayarlar > Bu kaynaktan izin ver** seçeneğini etkinleştirin.
3. Kurulum tamamlandıktan sonra **Vardiya Özeti** uygulamasını açın.

---

## Kullanım Akışı

1. **WhatsApp Sohbetini Dışa Aktarın:**
   `Sohbet > Üç Nokta > Diğer > Sohbeti Dışa Aktar > Medyasız`
   Dışa aktarılan `.txt` veya `.zip` dosyasını doğrudan **Paylaş > Vardiya Özeti** ile açabilir ya da uygulama içindeki dosya seçiciyle yükleyebilirsiniz.
2. **Kişi Eşleştirme ve Tarih Aralığı:**
   Uygulama gönderen isimlerini otomatik çıkarır. **"Ben kimim?"** ve **"İşveren / İş yazan kişi kim?"** seçimlerini yapın (2 kişilik sohbette ilkini seçince diğeri otomatik atanır). İsteğe bağlı olarak tarih aralığı filtresi uygulayın.
3. **API Anahtarı ve Model Ayarları:**
   Kendi **Google AI Studio API** anahtarınızı girin.
   - Varsayılan model: `gemini-helium` (düzenlenebilir)
   - Varsayılan düşünme seviyesi: `XHIGH` (`HIGH`, `MEDIUM`, `LOW` seçenekleriyle)
   - Gönderim öncesi tahmini karakter ve token sayısı (`karakter / 3.5`) anlık gösterilir.
4. **Tek Seferlik Derin Analiz & Yerel Kayıt:**
   Analiz sonucu cihazınızda `filesDir/reports/` altında JSON olarak saklanır; kota harcamadan geçmiş raporlarınıza her zaman tekrar dönebilirsiniz.

---

## Özellikler

### 1. Türkçe Uyumlu WhatsApp Parser (`WhatsAppParser.kt`)
- Android ve iPhone Türkçe/İngilizce tarih formatlarını kayıpsız ayrıştırır (`28.12.2026 14:35 - ...`, `28/12/2026, 14:35 - ...`, `[28.12.2026 14:35:10] ...`).
- Çok satırlı mesajları birleştirir, görünmez Unicode karakterlerini temizler (`\u200E`, `\u200F`, `\u202F`, `\uFEFF`), sistem satırlarını atlar, medya ve silinmiş mesajları sayar.
- `.zip` içindeki `.txt` sohbet dosyasını otomatik çıkarır.
- API çağrısı yapmadan **yerel deterministik istatistikleri** hesaplar: mesaj dağılımı, ortalama yanıt süresi, en yoğun gün/saat, en uzun sessizlik süresi.
- Mesajları Gemini'ye haftanın günü ve rol etiketiyle normalize ederek gönderir: `[2026-12-28 Pzt 14:35] [ISVEREN | BEN] Gönderen: Mesaj`.

### 2. Gemini Helium (`XHIGH`) Entegrasyonu (`GeminiAnalyzer.kt`)
- Resmi Gemini REST endpoint'ini doğrudan OkHttp ile çağırır (`readTimeout: 15 dk`, `writeTimeout: 2 dk`, `connectTimeout: 30 sn`).
- `thinkingConfig.thinkingLevel` (`XHIGH` varsayılan), `maxOutputTokens: 65536`, `responseMimeType: "application/json"` ve katı OpenAPI 3.0 alt kümesi `responseSchema` kullanır (`thinkingBudget`, `temperature`, `topP`, `topK` gönderilmez).
- Yanıttaki `thought == true` düşünme parçalarını atlayıp yalnızca gerçek JSON çıktısını ayrıştırır.
- Her vardiya için iş tarihi (`shift_date`), yazıldığı tarih (`assigned_at`), iptal/cevap tarihi (`action_at`), vardiyadan kaç saat önce haber verildiği (`hours_notice_before_shift`), birebir alıntılar ve güven seviyesini çıkarır.
- HTTP 400, 429, timeout ve JSON parse hatalarında anlaşılır Türkçe mesaj, **Yeniden Dene** ve **Ham Yanıtı Gör** seçenekleri sunar.

### 3. 4 Sekmeli Wrapped Sonuç Arayüzü
- **Hikâye (`WrappedStoryScreen.kt`):** `HorizontalPager` ile 7 kaydırılabilir Story kartı, ilerleme çubukları, halka/donut grafik, en çok iptal edilen gün ve aylık trend, dönüm noktaları, son dakika vs erken iptal analizi, Green/Red Flag rozetleri ve **1080×1920 PNG** olarak paylaşılabilir özet kartı (`SummaryCardRenderer.kt`).
- **Takvim (`CalendarHeatmapScreen.kt`):** Aylık ve yıllık (*Year in Pixels*) ısı haritası. Bir güne dokununca açılan BottomSheet'te vardiya detayı, alıntılar, iptal tarih-saati ve durumu **manuel düzeltme** seçenekleri (kayıt ve istatistikler anında güncellenir).
- **Grafikler (`ChartsScreen.kt`):** Aylık yazılan vs iptal çubuk grafiği, haftanın günlerine göre iptaller, iptal nedenleri dağılımı, saatlik mesajlaşma yoğunluğu ve ortalama yanıt süresi kartları.
- **Kayıtlar (`ShiftLogScreen.kt`):** Arama çubuğu, durum filtre çipleri, kronolojik vardiya kartları, hızlı manuel durum düzenleme ve Excel uyumlu **UTF-8 BOM CSV** dışa aktarma (`CsvExporter.kt`).

---

## Gizlilik ve Güvenlik
- Uygulama yalnızca kullanıcının kendi girdiği Google AI Studio API anahtarını kullanır; proje içinde gömülü anahtar yoktur.
- "Cihazda şifreli hatırla" açıkken API anahtarı **Android Keystore (AES/GCM/NoPadding)** ile şifrelenerek `DataStore Preferences` içinde saklanır ve tek dokunuşla silinebilir.
- Sohbet dosyaları ve analiz raporları yalnızca cihazda yerel olarak tutulur ve yalnızca kullanıcı **Derin Analizi Başlat** dediğinde resmi Gemini API endpoint'ine gönderilir.

---

## Teknoloji Yığını ve Proje Yapısı

- **Dil / UI:** Kotlin, Jetpack Compose, Material Design 3 (koyu `#09090F` aurora & glassmorphism tema)
- **Fontlar:** `Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono` (yerel `res/font/` kaynakları)
- **Ağ & Veri:** OkHttp, `kotlinx-serialization-json`, AndroidX DataStore Preferences, Android Keystore AES-GCM, Coil
- **Hedef:** `minSdk = 24`, `targetSdk = 37`, edge-to-edge & adaptive layout (`NavigationBar` / `NavigationRail`)

```text
app/src/main/java/com/example/
├── MainActivity.kt              # Edge-to-edge kabuk, intent-filter yönetimi, adaptive navigasyon
├── MainViewModel.kt             # Uygulama durumu, dosya yükleme, iptal edilebilir analiz, rapor kaydı
├── ImportScreen.kt              # 3 adımlı içe aktarma, kişi eşleştirme, API ayarları ve geçmiş raporlar
├── AnalyzingScreen.kt           # Aurora bekleme ekranı, sayaç, iptal ve hata/ham yanıt ekranı
├── WrappedStoryScreen.kt        # 7 kartlı Story Wrapped deneyimi
├── CalendarHeatmapScreen.kt     # Aylık ve yıllık ısı haritası + BottomSheet manuel düzeltme
├── ChartsScreen.kt              # Canvas grafikler ve mesajlaşma istatistikleri
├── ShiftLogScreen.kt            # Filtreli vardiya kayıt defteri ve CSV paylaşımı
├── WhatsAppParser.kt            # Türkçe WhatsApp .txt/.zip ayrıştırıcı ve istatistik motoru
├── GeminiAnalyzer.kt            # Gemini REST API istemcisi (thinkingLevel, responseSchema)
├── ReportModels.kt              # Veri modelleri ve API 24 uyumlu DateHelper
├── ReportRepository.kt          # Yerel JSON rapor deposu ve şifreli API anahtarı saklama
├── CsvExporter.kt               # UTF-8 BOM CSV üretici ve FileProvider paylaşımı
├── SummaryCardRenderer.kt       # Paylaşılabilir PNG özet kartı oluşturucu
├── GlassComponents.kt           # Ortak aurora arka plan, cam kart ve durum bileşenleri
└── ui/theme/                    # Color.kt, Type.kt, Theme.kt
```

---

## Kaynaktan Derleme ve Test

```bash
# Debug APK derleme
./gradlew :app:assembleDebug

# Birim ve Robolectric testlerini çalıştırma
./gradlew :app:testDebugUnitTest
```

Çıktı konumu: `app/build/outputs/apk/debug/app-debug.apk`
