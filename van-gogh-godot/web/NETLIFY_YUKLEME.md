# Van Gogh Yolculuğu'nu tarayıcıda yayınlamak (Netlify)

Bu klasör oyunun tarayıcı sürümüdür. Telefonda (Chrome, Safari, Samsung İnternet)
ve bilgisayarda (Chrome, Edge, Firefox, Safari) açılır. Yükleme için hiçbir program
kurmana gerek yok.

## Klasörde neler var

| Dosya | Ne işe yarar |
|---|---|
| `index.html` | Oyunun açılış sayfası (yükleme ekranı Türkçe) |
| `index.wasm` | Oyun motoru (32 MB, tarayıcı bir hafta saklar) |
| `index.pck` | Oyunun kendisi: tablolar, sesler, arabalar (yaklaşık 20 MB) |
| `index.js`, `index.audio.*.js` | Motoru başlatan küçük dosyalar |
| `_headers` | Netlify'a hangi dosyanın nasıl gönderileceğini söyler |
| `netlify.toml` | Netlify'a "bu klasörü olduğu gibi yayınla" der |

## Sürükle bırak ile yükleme (en kolay yol)

1. Zip dosyasını bilgisayarında aç. İçinden `van-gogh-web` klasörü çıkar.
   Klasörün içinde doğrudan `index.html` görünmeli.
2. Tarayıcıda **app.netlify.com** adresine gir ve hesabınla oturum aç
   (hesabın yoksa ücretsiz açabilirsin).
3. Sol menüden **Sites** (Siteler) sayfasına geç.
4. Sayfanın altındaki **"Drag and drop your site output folder here"** kutusuna
   `van-gogh-web` klasörünü sürükleyip bırak. Klasörün kendisini bırak, zip'i değil.
5. Yükleme bir iki dakika sürer. Bitince Netlify sana
   `rastgele-isim.netlify.app` gibi bir adres verir. O adres oyunun adresidir.
6. İstersen **Site configuration → Change site name** ile adı
   `vangogh-yolculugu` gibi bir şeye çevirebilirsin.

## Güncelleme

Oyunun yeni bir sürümü geldiğinde:

1. Netlify'da sitenin sayfasını aç, **Deploys** sekmesine geç.
2. Yeni `van-gogh-web` klasörünü aynı kutuya sürükle.
3. Adres değişmez. Oyuncular sayfayı yenileyince yeni sürüm gelir.

## Telefonda oynarken

- İlk açılışta yaklaşık 25 MB indirilir. Wi-Fi'de bir iki dakika sürebilir;
  sonraki açılışlar çok daha hızlıdır.
- Oyun açılınca üstte **Tam ekran** düğmesi çıkar. Basınca adres çubuğu kaybolur,
  oyun bütün ekranı kullanır. (iPhone Safari bunu desteklemez, düğme orada görünmez.)
- Telefonu dik ya da yatay tutabilirsin, düğmeler kendini yerleştirir.
- Telefonda grafik kalitesi kendiliğinden **Akıcı** başlar. Bilgisayarda **Dengeli**.
  Ayarlar'dan değiştirebilirsin; seçim tarayıcıda saklanır.
- Ses, ekrana ilk dokunuşta açılır (tarayıcılar sesi ancak bir dokunuştan sonra çalar).

## Bilgisayarda oynarken

- **W** ya da yukarı ok: gaz (iki kez bas: geri), **A / D** ya da sol/sağ ok: dön,
  **S** ya da aşağı ok: fren, **F**: uç, **O**: otomatik sürüş,
  **Esc**: duraklat. Ekrandaki düğmelere fareyle de basabilirsin.

## Sorun olursa

| Ne görüyorsun | Ne yapmalı |
|---|---|
| "Bu tarayıcı oyunu çalıştıramıyor" yazısı | Chrome, Edge, Firefox ya da güncel Safari ile dene. Tarayıcının WebGL 2 desteği olmalı. |
| Yükleme çubuğu takılı kalıyor | Sayfayı yenile. Çok eski bir telefonda bellek yetmeyebilir. |
| Siyah ekran | Tarayıcı ayarlarında "donanım hızlandırma" açık olmalı. |
| Netlify "Page not found" diyor | Klasörü bırakırken içinde doğrudan `index.html` olduğundan emin ol (bir klasör daha içte olmamalı). |

## Kendi bilgisayarında denemek

`index.html` dosyasına çift tıklamak işe yaramaz; tarayıcılar oyunu ancak bir
sunucudan açar. Bilgisayarında Python varsa klasörün içinde şunu çalıştırıp
tarayıcıda `http://localhost:8000` adresini açabilirsin:

```
python -m http.server 8000
```
