# Van Gogh Yolculuğu (Godot 4 / Android)

Van Gogh tablolarının içinde klasik bir arabayla yapılan huzurlu bir yolculuk. On iki boyalı bölge,
her bölgede üç görev (toplam 36), Van Gogh'un hayatını anlatan 12 bölümlük hikâye modu, beş klasik
kupe, direksiyonda şapkalı Van Gogh, yedi kamera açısı, yağmur, kar, sis, toz, nehir ve deniz,
yollarda tablolardaki insanlar, tarlalarda hayvanlar ve kuşlar, kendi kendine çalan sakin müzik.
Proje **Godot 4.8** ve **GDScript** ile yazıldı. Tek dış resim hikâye ekranındaki Van Gogh
portresi (1887, kamu malı). Dünya, arabalar ve sesler oyun açılırken koddan üretilir.
Görsel kurallar: `docs/DUNYA_SANAT_KITABI.md`.

## 1. Önce bunu oku

Oyunu açmanın ve dosyalarla oynamanın kısa yolu `NASIL_ACILIR.md` dosyasında.
Bu zip'te hazır APK yok; istersen 3. bölümdeki adımlarla kendin çıkarabilirsin.

## 2. Projeyi bilgisayarda açmak

1. https://godotengine.org/download adresinden **Godot 4.8** (standart sürüm, .NET değil) indir ve aç.
2. Proje Yöneticisi > **İçe Aktar** > bu klasördeki `project.godot` dosyasını seç.
3. Sağ üstteki ▶ (F5) ile oyunu bilgisayarda dene. Klavye: W/S gaz-fren, A/D direksiyon, Boşluk el freni, V kamera, R yağmur, B fırça efekti, P fotoğraf, C sabit hız, H korna, M ses, Esc mola.

## 3. Kendi APK'nı çıkarmak

Bir kerelik kurulum:

1. **Dışa aktarma şablonları:** Godot'ta *Editör > Dışa Aktarma Şablonlarını Yönet > İndir ve Kur*.
2. **Java (JDK 17 ya da 21):** https://adoptium.net adresinden "Temurin 17" ya da "21" kur.
3. **Android SDK:** En kolayı Android Studio'yu kurmak (https://developer.android.com/studio). Açınca SDK kendiliğinden iner. Android Studio'da *SDK Manager*'dan şunların kurulu olduğuna bak: Android SDK Platform-Tools, Android SDK Build-Tools, Android SDK Command-line Tools, Android 15/16 platformu.
4. Godot'ta *Editör > Editör Ayarları > Dışa Aktar > Android*:
   - **Java SDK Path:** JDK klasörü (ör. `C:\Program Files\Eclipse Adoptium\jdk-17...`)
   - **Android SDK Path:** SDK klasörü (Windows'ta genelde `C:\Users\<adın>\AppData\Local\Android\Sdk`)
   - **Debug Keystore:** Godot boş bırakırsan kendisi bir deneme anahtarı üretir.

APK'yı üretmek:

1. *Proje > Dışa Aktar* menüsünü aç. "Android" ayarı hazır gelir (`export_presets.cfg`).
2. **Projeyi Dışa Aktar** düğmesine bas, "Hata Ayıklama ile Dışa Aktar" işaretli kalsın, dosya adını `VanGoghYolculugu.apk` yap.
3. Çıkan APK'yı telefona kurmak için `TELEFONA_KURMA.md` dosyasındaki 4. bölümü izle. Telefon USB ile bağlıysa ve geliştirici seçeneklerinde USB hata ayıklama açıksa, Godot'un sağ üstündeki Android simgesiyle tek tuşla da kurulur.

Google Play'e yüklemek istersen: kendi **release keystore**'unu oluştur
(`keytool -genkeypair -v -keystore vangogh.keystore -alias vangogh -keyalg RSA -keysize 2048 -validity 10000`),
Dışa Aktar penceresinde *Keystore > Release* alanlarına gir, "Hata Ayıklama ile Dışa Aktar" işaretini kaldır.
Play Store APK yerine AAB ister: *Gradle Build > Use Gradle Build* açıp *Export Format*'ı AAB yap
(bunun için *Proje > Android Derleme Şablonunu Kur* gerekir). Bu anahtarı kaybetme, güncellemeler aynı anahtarla imzalanmalı.

Komut satırından: `godot --headless --path . --export-debug "Android" build/VanGoghYolculugu.apk`

## 4. Tablonun içinde gibi görünmesi için

- Her bölgenin kendi saati, havası ve paleti var (`scripts/autoload/regions.gd`).
- Gökyüzü her yönde kesintisiz dönen fırça darbeleri ve girdaplarla çizilir (`shaders/sky.gdshader`).
- Dünyanın her yönü dolu: yol kenarında sık çiçek, ortada ağaç, ev, insan, hayvan; uzakta iki kat dağ halkası, nehir ya da deniz.
- Ekranın tamamına yağlı boya efekti: akış yönünde fırça izi, kalın boya kabartması, tuval dokusu (`shaders/brush_post.gdshader`). Bölüme girerken görüntü boş tuvalin üstüne boyanarak belirir.
- Filmic ton eşleme, parıltı ve ölçülü doygunluk (`scripts/world/world_env.gd`).

## 5. Telefonda performans

- Ayarlar > **Grafik kalitesi**: Akıcı (gölge yok, az ağaç, 3B görüntü %67 çözünürlük), Dengeli (telefonda varsayılan, %80), Zengin (gölgeler, en sık çiçek ve orman, tam çözünürlük).
- Arazi, çiçekler, ağaçlar, evler, insanlar ve hayvanlar ekran kartında (shader) yerleştirilir; işlemci her karede yalnızca arabayı, çarpışmayı ve görevi hesaplar.
- Eski telefonlarda Vulkan yoksa oyun kendiliğinden OpenGL ES 3'e geçer.

## 6. Klasörler

```
project.godot            proje ayarları (yatay ve dikey ekran, mobil çizici, otomatik yüklenenler)
docs/                    dünya sanat kitabı
export_presets.cfg       Android dışa aktarma ayarı (arm64, com.vangogh.yolculugu)
scenes/main.tscn         tek sahne; her şey main.gd'den kurulur
scripts/main.gd          oyunun yöneticisi: durumlar, girişler, fotoğraf, Android geri tuşu
scripts/autoload/        Regions (12 bölge, 36 görev), GameData (arabalar, kayıt, tuşlar), Sound (sesler, müzik)
scripts/world/           arazi ve yollar, çiçekler, ağaç ve evler, insan ve hayvanlar, dağ halkaları, su, gök, hava
scripts/car/             araba modelleri, sürüş fiziği
scripts/game/            görev kuralları, kamera
scripts/ui/              menü, ekran göstergeleri, dokunmatik düğmeler
shaders/                 arazi, çiçek, gökyüzü, fırça efekti, boya dokusu
tests/smoke.gd           otomatik deneme (APK'ya girmez): godot --path . -- --smoke
tests/panels.tscn        12 kamera açısından görüntü panoları: godot --path . res://tests/panels.tscn -- --regions starry,cafe
```

Kayıtlar ve fotoğraflar oyunun kendi klasörüne yazılır (`user://kayit.cfg`, `user://fotograflar/`).
