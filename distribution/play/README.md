# Google Play hazırlık paketi

Tarih: 3 Aralık 2026. Geliştirici: **Onur Atabay**.

**Durum:** Uygulama Google Play Console'da oluşturuldu (`com.onuratabay.tvchannels`, App ID `4976475138277910780`), uygulama kurulumu **11/11** tamamlandı, **Android TV** form faktörü etkinleştirildi ve imzalı `0.1.0 (1)` AAB paketi **Dahili test** kanalında yayına alındı (**3.086** Android TV cihazı uyumlu). **Kapalı test (Alpha)** `0.1.0 (1)` taslağı hazırlandı; incelemeye gönderilmeden önce yalnızca **Erişilebilirlik hizmetleri** beyanı (liste dışı gösterim videosu bağlantısı dahil) bekleniyor. Üretici kanal sırasını değiştiren deneysel özellikler dağıtım paketinde kapalıdır.
Bu paket, özgün masaüstü uygulamasının tüm TV işlevlerinin Android'de doğrulandığı anlamına gelmez.

## Kimlik ve varlıklar

- Uygulama: **TV Kanal Yöneticisi** / **TV Channel Manager**.
- applicationId: `com.onuratabay.tvchannels` (Play Console'da kayıtlı; Play App Signing etkin).
- Varsayılan mağaza dili: Türkçe (`tr-TR`). İkinci dil: İngilizce (`en-US`).
- Paketler: `../builds/`; 0.1.0 (1), target SDK 36, min SDK 26, 16 KB bellek sayfası destekli.
- `graphics/icon-512.png`: 512 × 512 mağaza simgesi.
- `graphics/feature-1024x500.png` ve `graphics/feature-1024x500-en.png`: 1024 × 500 Türkçe ve İngilizce tanıtım görselleri.
- `graphics/tv-banner-1280x720-tr.png` ve `graphics/tv-banner-1280x720-en.png`: 1280 × 720 Google Play Android TV banner'ları.
- `screenshots/tr-TR/` ve `screenshots/en-US/`: Gerçek dağıtım APK'sından yakalanmış 4'er adet 1920 × 1080 (16:9) TV ekran görüntüsü (`01-channel-list.png`, `02-channel-actions.png`, `03-sorted-hd.png`, `04-privacy.png`).
- Uygulama içi TV başlatıcı banner'ları (320 × 180): `../../android/app/src/main/res/drawable-xhdpi/tv_banner.png` ve `drawable-tr-xhdpi/tv_banner.png`.
- `tr-TR/` ve `en-US/`: yayınlanacak özelliklerle sınırlı mağaza açıklamaları.
- Gizlilik politikası: `privacy-policy.html` (canlı HTTPS adresi: `https://onuratabay.github.io/uydu-kanal-listesi-duzenleme/privacy-policy.html`, destek e-postası: `onuratabay@gmail.com`).

## Console'da tamamlananlar

- Gizlilik politikası GitHub Pages üzerinde HTTPS ile yayına alındı ve Console'a kaydedildi.
- Play App Signing etkinleştirildi; ilk imzalı AAB yüklemesiyle yükleme anahtarı kaydedildi.
- Uygulama içeriği ilk 10 beyanı (gizlilik politikası, reklam, oturum açma, IARC içerik derecelendirme, hedef kitle `18+`, veri güvenliği, reklam kimliği, resmi kurum, finans, sağlık) tamamlandı.
- Mağaza ayarları (`Araçlar`, iletişim `onuratabay@gmail.com`, web sitesi `https://www.onuratabay.com/`) tamamlandı.
- `Varsayılan mağaza girişi` (`tr-TR` ve `en-US` metinler + görseller) 0 hatayla kaydedildi.
- `Gelişmiş ayarlar → Form faktörü → Android TV` dağıtımı etkinleştirildi.
- **Dahili test** (3/3): `0.1.0 (1)` yayında (`testciler` 14 test kullanıcısı; katılım bağlantısı `https://play.google.com/apps/internaltest/4700160700162113225`).
- **Kapalı test (Alpha)** (3/5): 178 ülke/bölge, `testers-community@googlegroups.com` test grubu seçildi ve `0.1.0 (1)` sürümü kitaplıktan taslak olarak oluşturuldu.

## Yayın için kalan gerçek işler

1. **Erişilebilirlik hizmetleri beyanını tamamlayın:** AAB içindeki `BIND_ACCESSIBILITY_SERVICE` nedeniyle Console'da `Uygulama içeriği → Erişilebilirlik hizmetleri` beyanı açıldı (`isAccessibilityTool` tanımlı değil — engelli erişilebilirlik aracı olarak beyan edilmedi).
   - Kullanım: `Uygulama işlevselliği`
   - Hassas veriler (kişisel/hassas veri toplama veya paylaşma): `Hayır`
   - **Belirgin biçimde açıklama videosu (zorunlu):** Uygulama içindeki belirgin erişilebilirlik açıklamasını, kullanıcı onayını, Android Erişilebilirlik ayarlarından hizmetin etkinleştirilmesini ve özelliğin kullanımını gösteren kısa (≤3 dk) liste dışı YouTube videosu yükleyip bağlantısını girin. (Gerçek cihaz gösterimi önerilir; emülatör görüntüsü üretici entegrasyonunun kanıtı değildir.)
2. **Kapalı test (Alpha) sürümünü onaylayıp incelemeye gönderin:** Erişilebilirlik beyanı kaydedildikten sonra `Kapalı test` `0.1.0 (1)` taslağındaki engel kalkar (`Sürümü önizleyin ve onaylayın` → `Sürümü incelenmek üzere Google'a gönderin`).
3. *(İsteğe bağlı)* İngilizce mağaza girişinde (`en-US`) Türkçe yerine İngilizce ekran görüntülerinin görünmesi için `screenshots/en-US/` klasöründeki 4 PNG'yi Öğe Kitaplığı'na ekleyip değiştirebilirsiniz.
4. **Gerçek TV doğrulaması:** Gerçek TV'de dahili test kurulumu, okuma, dosya seçicisi, kumanda, uygulama kapanması ve izin reddi akışlarını test edin. Yazmayı açmadan önce LiveTV `3.3.143.2` üzerinde tek taşıma ve kesinti senaryolarını fiziksel TV'de doğrulayın.
5. **Kapalı test koşulunu tamamlayın:** Kişisel hesapta üretim erişimi için en az 12 test kullanıcısının 14 gün kesintisiz kapalı teste katılması gerekir (şu an 0 kayıtlı).
6. **Üretime başvurun ve yayınlayın:** Üretim erişimi ve Google TV kalite/politika onaylarından sonra herkese açık yayına geçin.

## Resmi kaynaklar

- [TV kalite gereksinimleri](https://developer.android.com/develop/adaptive-apps/quality-guidelines/tv-app-quality)
- [TV uygulaması oluşturma](https://developer.android.com/training/tv/get-started/create)
- [Android TV kanal erişim sınırları](https://source.android.com/docs/devices/tv)
- [Erişilebilirlik API politikası ve beyanları](https://support.google.com/googleplay/android-developer/answer/10964491)
- [Hedef SDK kuralları](https://support.google.com/googleplay/android-developer/answer/11926878)
- [Gizlilik ve inceleme hazırlığı](https://support.google.com/googleplay/android-developer/answer/9859455)
- [Yeni kişisel hesaplar için test koşulları](https://support.google.com/googleplay/android-developer/answer/14151465)
