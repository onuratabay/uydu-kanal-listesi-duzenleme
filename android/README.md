# Android TV / Google TV sürümü

Geliştirici: **Onur Atabay**. Uygulama kimliği: `com.onuratabay.tvchannels`.
Sürüm: `0.1.0`, versionCode: `1`. Java 17, compile/target SDK 36, minimum SDK 26.

Bu modül TV'ye kurulan yerel Android uygulamasıdır. React/Node masaüstü aracı kök dizinde çalışmaya devam eder.
Telefon uygulaması değildir; manifest Android TV/Google TV ve kumanda kullanımına göre tanımlanmıştır.

## Kullanılabilen özellikler

- Kumandayla kanal seçme, yukarı/aşağı, başa/sona ve sıra numarasına taşıma.
- İsim ve HD/UHD öncelikli sıralama; geri al/yinele; ilk sıraya dönme.
- Masaüstü aracının JSON yedeklerini, hedef sırasını ve CSV çıktılarını açma.
- JSON/CSV dışa aktarma; yerel otomatik kayıt ve önceki belgeyi yükleme.
- Türkçe/İngilizce arayüz; TV başlatıcı simgesi ve yerelleştirilmiş banner.
- Açık kullanıcı isteğiyle Xiaomi LiveTV yeniden düzenleme ekranından liste okuma.

Dosya aktarımı Android sistem dosya seçicisini kullanır. Bazı TV üreticileri bu bileşeni sağlamaz;
bu cihazlarda uygulama dosya aktarımının kullanılamadığını bildirir. Dosya düzenleme, TV'nin kanal
veritabanını değiştirmez. JSON/CSV çıktısı üreticinin USB kanal veritabanı biçimi değildir.

## TV erişimi ve sınırlar

Normal Android uygulamalarına başka TV girdilerinin sistem kanal veritabanına genel yazma izni verilmez.
Bu nedenle üreticinin ekranını kullanan bir adaptör vardır; yalnızca `com.mitv.livetv` paketinde çalışır.
Şu an başka üretici adaptörü yoktur. Paket yüklü olması gerçek cihaz uyumluluğunu kanıtlamaz.

İsteğe bağlı erişilebilirlik hizmeti Android 13+ DPAD sistem eylemlerini kullanır. Hizmet, yalnızca
uygulamadan açıkça başlatılan oturumda çalışır; diğer uygulamaların ekranlarını işlemez. Kanal sırası
okunurken yalnızca boşta olan yeniden düzenleme listesinde gezinir. Ekrandan çıkılırsa işlem durur.
İki dakikalık ekran açma süresi, toplam işlem zaman aşımı ve kanal adımı üst sınırı vardır.
Tam tur doğrulanmadan kısmi liste kaydedilmez. Özdeş ad/numaralı kanallar güvenle ayrılamaz.

**Sistem kanal sırasını değiştirme yalnızca debug/dahili test APK'sında açıktır.**
LiveTV sürümü tam olarak `3.3.143.2` olmalıdır. Bu sürüm kontrolü cihaz testinin yerine geçmez.
Dağıtım APK ve AAB'sında `TV_WRITE_ENABLED=false` olduğu için yazma düğmeleri yoktur ve servis de yazmayı reddeder.
Android sürümü, paket veya ekran desteklenmiyorsa dosya düzenleme kullanılabilir.

Deneysel yazmada önce listenin tamamı yeniden taranır ve belgeyle karşılaştırılır. Her işlem kullanıcı
hedefine göre hesaplanmış belirli bir taşımadır. Her odak, tutulan kanal, hedef numara ve son ekran kontrol edilir.
Numara düğmesi erişilebilirlik tıklamasını desteklemiyorsa koordinat dokunuşuna dönülmez; işlem durur.
Numaralar bilinmiyor veya yineleniyorsa yazma başlatılmaz. Kanal silme uygulanmamıştır.
Uygulama/servis yeniden başlatılırsa otomasyon kendiliğinden devam etmez.

**Deneme akışı:** erişilebilirlik açıklamasını okuyup izin verin → TV ekranından oku → Canlı TV'de
“Kanalları yeniden düzenle” ekranını açın → kumandaya dokunmayın → sonuç bildiriminden sonra uygulamaya
dönün → bir kanalı taşıyın → “Tek taşıma dene” ile açık onay verin. Önce fiziksel TV'de doğrulayın.
Ana ekran tuşuyla LiveTV'den çıkmak oturumu durdurur. Taşıma modu açık kalırsa TV'de elle kapatın;
yeniden denemeden önce listeyi okuyun. Sonuç belirsiz olduğunda otomatik tekrar yapılmaz.

## Derleme

Java 17 ve Android SDK 36 / build-tools 36.0.0 gereklidir. Android Studio'da bu `android/` klasörünü açabilirsiniz.
SDK yolunu `ANDROID_HOME` ile veya git dışında tutulan `local.properties` ile ayarlayın.

```bash
cd android
./gradlew testDebugUnitTest assembleDebug bundleRelease lint
```

Varsayılan `bundleRelease` imzasızdır. Google Play'e yüklemek için imzalı paket üretin:

```bash
# Depo kökünde; bir kere çalıştırılır. Mevcut anahtarın üzerine yazmaz.
python3 android/release.py --create-upload-key

# Sonraki sürümlerde aynı anahtarı kullanır.
python3 android/release.py
```

Komut birim testlerini, APK/AAB derlemelerini ve Lint'i çalıştırır. Çıktılar `distribution/builds/` klasöründedir:

| Dosya | Amaç |
|---|---|
| `tv-channel-manager-internal.apk` | Deneysel yazma içeren debug APK; uygulama kimliği `.debug` eki taşır, Play'e yüklenmez. |
| `tv-channel-manager-release.apk` | Yerel yükleme anahtarıyla imzalı, yazması kapalı dağıtım APK'sı. |
| `tv-channel-manager-release.aab` | Yerel yükleme anahtarıyla imzalı Google Play yükleme paketi; yazma kapalı. |

Yükleme anahtarı `.signing/upload.jks`, parolaları `.signing/upload-credentials.json` içindedir. Klasör
ve dosyalar yalnız kullanıcı erişimine açık oluşturulur, git dışında tutulur. Bu iki dosyayı birlikte güvenli
bir yere yedekleyin; paylaşmayın veya depoya eklemeyin. Play App Signing kurulumu Console'da ayrıca tamamlanmalıdır.
Mevcut anahtar `TVKM_UPLOAD_STORE`, `TVKM_UPLOAD_STORE_PASSWORD`, `TVKM_UPLOAD_KEY_ALIAS`,
`TVKM_UPLOAD_KEY_PASSWORD` ortam değişkenleriyle Gradle'a da verilebilir.

Mağaza metinleri, gizlilik taslağı, varlıklar ve kalan adımlar: `../distribution/play/README.md`.

## Kontroller

14 Android çekirdek birim testi; masaüstü dosya uyumluluğu, CSV tırnak/satır ayrıştırması, bozuk veri,
kanal kimliği benzersizliği, geri al/yinele, kalite sıralaması ve rastgele taşıma planlarını kapsar.
Bunlar gerçek üretici ekranı otomasyonunun uçtan uca testleri değildir. Gerçek Xiaomi TV'de
erişilebilirlik okuması, tuş takımı ve taşıma doğrulaması dağıtım öncesi ayrı ayrı denenmelidir.
