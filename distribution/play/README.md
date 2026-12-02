# Google Play hazırlık paketi

Tarih: 2 Aralık 2026. Geliştirici: **Onur Atabay**.

**Durum:** Android uygulaması ve imzalı paketler hazırlandı. Uygulama Google Play'de henüz oluşturulmadı,
incelemeye gönderilmedi veya yayınlanmadı. Üretici kanal sırasını değiştiren deneysel özellikler dağıtım paketinde kapalıdır.
Bu paket, özgün masaüstü uygulamasının tüm TV işlevlerinin Android'de doğrulandığı anlamına gelmez.

## Kimlik ve varlıklar

- Uygulama: **TV Kanal Yöneticisi** / **TV Channel Manager**.
- applicationId: `com.onuratabay.tvchannels`; Console kullanılabilirlik kontrolü olumlu döndü, henüz kaydedilmedi.
- Varsayılan mağaza dili: Türkçe. İkinci dil: İngilizce.
- Paketler: `../builds/`; 0.1.0 (1), target SDK 36, min SDK 26.
- `graphics/icon-512.png`: 512 × 512 mağaza simgesi.
- `graphics/feature-1024x500.png` ve `graphics/feature-1024x500-en.png`: 1024 × 500 Türkçe ve İngilizce tanıtım görselleri.
- `graphics/tv-banner-1280x720-tr.png` ve `graphics/tv-banner-1280x720-en.png`: 1280 × 720 Google Play Android TV banner'ları.
- `screenshots/tr-TR/` ve `screenshots/en-US/`: Gerçek dağıtım APK'sından yakalanmış 4'er adet 1920 × 1080 (16:9) TV ekran görüntüsü (`01-channel-list.png`, `02-channel-actions.png`, `03-sorted-hd.png`, `04-privacy.png`).
- Uygulama içi TV başlatıcı banner'ları (320 × 180): `../../android/app/src/main/res/drawable-xhdpi/tv_banner.png` ve `drawable-tr-xhdpi/tv_banner.png`.
- `tr-TR/` ve `en-US/`: yayınlanacak özelliklerle sınırlı mağaza açıklamaları.
- `privacy-policy.html`: uygulamanın gerçek veri davranışını anlatan gizlilik metni taslağı.

Gizlilik sayfasında kamuya açık destek e-postası henüz yoktur. İletişim eklenmeden ve HTTPS üzerinde
yayınlanmadan Console'a gizlilik URL'si olarak girilmemelidir. Geliştirici hesabında görülen giriş
e-postası, kamuya açık destek adresi olarak kendiliğinden kullanılmadı.

## Console'da hazırlanan form

Tarayıcıda mevcut Onur Atabay geliştirici hesabı bulundu. Yeni uygulama formuna ad, paket adı,
Türkçe, “Uygulama” ve taslak için “Ücretsiz” seçimleri girildi. Son adımda iki beyan bulunuyor:
Geliştirici Program Politikaları'na uyumluluk ve ABD ihracat yasaları. Bu kutular işaretlenmedi;
uygulama oluşturma düğmesine basılmadı. Hukuki beyanlar için kullanıcı onayı gerekir.
Bu bir kaydedilmiş uygulama taslağı değildir; tarayıcıdaki doldurulmuş oluşturma formudur.

## Yayın için kalan gerçek işler

1. Kamuya açık destek e-postasını kullanıcıdan alın; gizlilik sayfasına ekleyip aktif HTTPS adresinde yayınlayın.
2. Console'daki beyanları kullanıcı onayıyla tamamlayıp uygulama kaydını oluşturun.
3. Play App Signing'i yapılandırın; yükleme anahtarının sertifikasını kaydedin. Sözleşme/anahtar
   yetkilendirmelerinde ilgili Console onaylarını alın.
4. İmzalı AAB'yı dahili test kanalına yükleyin. Debug APK ve `.debug` paketini yüklemeyin.
5. TV/Google TV form faktörünü ekleyin; cihaz uyumluluğunu ve TV kalite incelemesini tamamlayın.
6. Erişilebilirlik kullanım beyanını gerçek davranışla doldurun. `isAccessibilityTool=false`.
   Hizmetin yalnız kullanıcı başlattığında çalıştığını, paket kapsamını, yerel veriyi ve gezinmeyi açıklayın.
   Google'ın istediği gerçek cihaz gösterim videosunu hazırlayın; emülatör görüntüsü üretici entegrasyonunun kanıtı değildir.
7. Mağaza açıklamaları, gerçek uygulama ekran görüntüleri, banner ve simgeyi yükleyin.
8. Uygulama içeriği, veri güvenliği, reklam, erişim, hedef kitle ve içerik derecelendirme formlarını tamamlayın.
   Reklam/analiz/hesap/ağ SDK'sı yoktur. Ağ izni de yoktur. Bununla beraber erişilebilirlik kullanımı beyan edilmelidir.
   Hedef kitle ve derecelendirme cevapları geliştirici tarafından doğrulanmalıdır; otomatik olarak beyan edilmedi.
9. Gerçek TV'de okuma, dosya seçicisi, kumanda, uygulama kapanması ve izin reddi akışlarını test edin.
   Yazmayı açmadan önce LiveTV 3.3.143.2 üzerinde tek taşıma ve kesinti senaryolarını fiziksel TV'de doğrulayın.
10. Console'un bu yeni uygulama için gösterdiği test koşullarını tamamlayın. Yeni kişisel hesaplarda
    üretim erişimi için en az 12 test kullanıcısının 14 gün kesintisiz kapalı teste katılması gerekebilir.
    Diğer uygulamanın testinin tamamlanması, bu uygulamanın testini otomatik tamamlamaz.
11. Üretim erişimi ve Google TV kalite/politika onaylarından sonra yayınlayın. Bugün herkese açık yayın tamamlanmış değildir.

## Resmi kaynaklar

- [TV kalite gereksinimleri](https://developer.android.com/develop/adaptive-apps/quality-guidelines/tv-app-quality)
- [TV uygulaması oluşturma](https://developer.android.com/training/tv/get-started/create)
- [Android TV kanal erişim sınırları](https://source.android.com/docs/devices/tv)
- [Erişilebilirlik API politikası ve beyanları](https://support.google.com/googleplay/android-developer/answer/10964491)
- [Hedef SDK kuralları](https://support.google.com/googleplay/android-developer/answer/11926878)
- [Gizlilik ve inceleme hazırlığı](https://support.google.com/googleplay/android-developer/answer/9859455)
- [Yeni kişisel hesaplar için test koşulları](https://support.google.com/googleplay/android-developer/answer/14151465)
