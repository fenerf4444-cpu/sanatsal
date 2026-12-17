# Van Gogh Yolculuğu: oyunu bilgisayarda açmak ve değiştirmek

Bu zip, oyunun bütün dosyalarını içerir: sahneler, kodlar (GDScript), gölgelendiriciler, resimler.
APK yok; oyunu Godot'ta açıp oynayabilir ve istediğin yeri değiştirebilirsin.
Oyunu telefonuna kurmak istersen adım adım rehber: `TELEFONA_KURMA.md`.

## Açmak (5 dakika)

1. https://godotengine.org/download adresinden **Godot 4.8** ya da daha yenisini indir (standart sürüm, .NET değil). Kurulum gerekmez, dosyayı açman yeter.
2. Zip'i bir klasöre çıkar.
3. Godot açılınca **İçe Aktar** düğmesine bas, çıkardığın klasördeki `project.godot` dosyasını seç, **İçe Aktar ve Düzenle** de.
4. İlk açılışta Godot dosyaları bir kez hazırlar (bir iki dakika sürebilir).
5. Sağ üstteki ▶ düğmesi (ya da F5) oyunu başlatır.

## Nasıl sürülür (5 yaşındaki bir çocuk bile)

Telefonda:
- **Oklar (sol alt):** sola ya da sağa dön.
- **GAZ (sağ alt):** basılı tut, araba gitsin. **Gaza art arda iki kez dokun:** araba geri gider. Tek dokunuş yine ileri götürür.
- **FREN:** yavaşla, dur.
- **UÇ:** araba havalanır, tablonun üstünde süzülür. İnmek için yine **UÇ** (uçarken düğmede İN yazar).
- **OTO:** araba görev yerine kendi gider. Oklara ya da frene dokununca kapanır.

Vites düğmesi yok. Araba ağaçlara ve evlere takılmaz, yanlarından kayarak geçer; yoldayken direksiyonu
bırakınca yolun yönüne kendiliğinden döner.

Klavye: W ya da yukarı ok gaz (iki kez bas: geri), S fren, A/D dön, F uç, O otomatik sürüş,
V kamera, R yağmur, B fırça efekti, P fotoğraf, C sabit hız, H korna, M ses, Esc mola.
Oyun kolunda sol omuz uçar, sağ omuz otomatik sürer.

Ayarlarda kaliteyi **Akıcı** seçersen ekran fırça darbeleriyle yeniden boyanmaz, eski telefonlar
için daha hızlı olur. **Dengeli** ve **Zengin** kalitede tüm görüntü tek tek fırça darbeleriyle boyanır.

## Fırça darbeli grafik

Dünyadaki her şey Van Gogh'un kısa, kalın, çok renkli fırça darbeleriyle boyanır. Ortak boya
`shaders/vg_paint.gdshaderinc` içindedir: palet (krom sarısı, limon, sarı toprak, Prusya mavisi,
lacivert, viridyan...) ve iki kat üst üste binen darbe. Nerede kullanıldığı:

| Dosya | Ne yapar |
|---|---|
| `shaders/scenery.gdshader` | Ağaç yaprakları kıvrımlı darbeler, kenarı darbelerden oluşan siluet, koyu mavi kontur. `style`: 1 selvi (alev gibi yükselir), 2 badem çiçeği (beyaz-pembe), 3 sonbahar. Duvar ve çatılar geniş darbeler. |
| `shaders/flowers.gdshader` | Ayçiçeği yaprakları sivri, kökte turuncu uçta limon sarısı, kıl izli; göbek tohum noktalı. |
| `shaders/ground.gdshader` | Tarlalarda kıvrılan akış boyunca kısa darbeler, yollarda yol boyunca darbeler. Uzakta titremesin diye yumuşar. |
| `shaders/car_paint.gdshader` | Gece araba boyası ay ışığında sönük ve mavimsi kalır. |

Darbe boyunu değiştirmek için `vg_strokes(uv, boy, en)` çağrılarındaki sayılara bak.

## Menüler (Hiper-Canlı Casual)

Menüler parlak şeker renkli, altı kalın gölgeli, basınca içeri gömülen düğmelerle yapıldı.
Simgeler resim dosyası değil, `scripts/ui/icon_glyph.gd` içinde şekillerle çizilir.

| Dosya | Ne yapar |
|---|---|
| `scripts/ui/ui_kit.gd` | Renkler (`CANDY`), şeker düğme (`candy`), simge ekleme (`add_icon`), zıplayan düğme (`bouncy`), tema. |
| `scripts/ui/menu.gd` | Ana menü (büyük OYNA, yıldız sayacı, 8 renkli kare), tablo kartları, görevler, garaj, galeri, ayarlar, yardım, mola. |
| `scripts/ui/paint_rect.gd` | `setup_scene`: bölgenin renklerinden gök, toprak ve güneşli küçük manzara. |
| `scripts/ui/hud.gd` | Bölüm başı ve sonu kartı: yuvarlak köşeli, zıplayarak açılır. |

Bir düğmenin rengini değiştirmek için `menu.gd` içindeki `_candy(...)` ya da `_tile(...)` çağrısında
renk adını (`"sky"`, `"pink"`, `"green"`...) değiştir.

## Sesler ve müzik

Her tablonun kendi sakin müziği var (13 parça: ana menü teması, akordeonlu kafe valsi, Montmartre'ye caz piyano, karlı köye müzik kutusu, Akdeniz'e gitar...). Bölge değişince müzik
yumuşakça geçer. Toplanan her parça müziğin anahtarında bir nota çalar, yol boyunca küçük bir melodi çıkar.

Doğa sesleri bölgeye göre değişir: 12 kuş türü (karatavuk, ispinoz, tarlakuşu, kumru, guguk,
baykuş, bülbül, martı...) sağdan soldan, uzaktan yakından öter. Dere şırıltısı, deniz dalgaları,
yaprak hışırtısı, ağustos böcekleri, uçup giden arılar, uzaktan kilise çanı, dağda inek çanları,
kafede bardak şıngırtısı vardır. Uçarken rüzgâr artar, yerdeki sesler uzaklaşır.

**Ayarlar** ekranında genel ses, **Müzik** ve **Kuşlar ve doğa sesleri** için ayrı kaydırıcılar var.

Bütün bu sesler kayıt değildir, `tools/make_sounds.py` ile matematikle üretildi ve
`assets/sound/` klasörüne yazıldı. Yeniden üretmek için (Python, numpy, scipy ve ffmpeg gerekir):
`python3 tools/make_sounds.py` (yalnız birini üretmek için: `python3 tools/make_sounds.py music_cafe`).

## Gerçek tablolar

Her bölüm Van Gogh'un gerçek bir tablosundan kurulur (12 tablo, hepsi kamu malı; liste:
`assets/paintings/KAYNAKLAR.md`).

- **Gökyüzü tablonun kendisidir.** Tablonun ufkunun üstü göğe gerilir. Yola çıktığında tablonun
  ortası tam önünde durur, yanlara dönünce tablo aynalanarak devam eder. Yıldızlar, ay, güneş ve
  fenerler hafifçe ışıldar, boya çok hafif dalgalanır.
- **Bölüme giriş:** Tablo tam ekran açılır, üstte müze etiketi (adı, yılı, bulunduğu müze) durur.
  **Yola çık**'a basınca tablo fırça darbeleri hâlinde çözülür, içine dalarsın ve aynı manzaranın
  3B hâli belirir.
- **Renkler:** Göğün, sisin ve yerin renkleri tablodan alınıp biraz canlandırıldı.
- **Tablonun öğeleri yolda:** Yıldızlı Gece'nin dev selvisi ve kilisesi, Kumsalda Kayıklar'ın renkli
  kayıkları (sağda, kumsalda), Kavak Yolu'nun sıra kavakları, Montmartre'nin iki yel değirmeni,
  Selvili Buğday Tarlası'nın dev selvileri, Karlı Manzara'nın kırmızı damlı çiftlik evleri.
- **Menüler:** Bölge kartlarında, bölge sayfasında ve galeride artık gerçek tablolar görünür.
- Paris bölümü artık **Montmartre Değirmenleri**: Van Gogh'un o dönemki tablosu gibi bulutlu, çiseleyen bir gün.

Bir tablonun ufkunu ya da parıltısını ayarlamak için `scripts/autoload/paintings.gd` içindeki
`hor` (0 üst, 1 alt) ve `glow` değerlerini değiştir. Başka bir tablo koymak istersen aynı adla
`assets/paintings/` içine bir JPG koyman yeter.

## Yol sürprizleri, tablodaki insanlar ve kuşlar

Her tabloda yolun kenarında o tablonun insanları yaşıyor: Ayçiçeği tarlasında ekici ve
şövalesinin başında Vincent, Kafe'de garson ve masalarda oturanlar, buğday tarlasında orakçı,
Akdeniz'de kıyıda olta atan balıkçılar, Yıldızlı Vadi'de gece resim yapan Vincent. Arabayla
yaklaşınca dönüp el sallıyorlar; ekranda kim olduğu yazıyor ("Postacı Roulin seni görünce el salladı").

Yolda 110-190 metrede bir sürpriz çıkar:

- **Kuşlar:** yola konmuş bir sürü. Yaklaşınca kanat çırpıp havalanıyor (kargalar, martılar, kırlangıçlar, serçeler).
- **Hayvanlar:** inek, koyun ya da at sürüsü yolu geçiyor, arkasından çoban yürüyor; çan ve meleme sesi.
- **Girdap:** kelebekler, yapraklar, çiçek yaprakları, kar ya da ateş böcekleri arabanın etrafında dönüyor.
- **Altın yıldız:** içinden geçersen sürene 8 saniye eklenir (Huzur modunda süre yok, yine de parlar).
- **El sallayan yolcu:** yol kenarında bir kişi.

Gökyüzünde de tabloya uygun bir kuş sürüsü dönüyor (gece tablolarında yok).

Her görevin başında Vincent'in kardeşi Theo'ya yazdığı mektuplardan bir satır krem rengi bir
kartta çıkar, yolun yarısında ikinci satır gelir, görev bitince üçüncüsü kartın başında okunur.
Bu satırlar mektupların havasında kısaltılmış, sade cümlelerdir. Bitiş kartı yolda kaç sürpriz
gördüğünü ve kaç kişiyle selamlaştığını da söyler.

| Ne | Dosya |
|---|---|
| Hangi tabloda hangi insanlar, kuşlar, hayvanlar ve sürprizler | `scripts/game/surprises.gd` (en üstteki `REGION` listesi) |
| İnsan modelleri, kıyafetleri ve hareketleri (yürüme, ekme, olta, el sallama) | `scripts/world/figure.gd` |
| Kuş, kelebek, yaprak, ateş böceği sürüleri | `scripts/world/flock.gd` |
| Mektup satırları | `scripts/autoload/regions.gd` (her bölgenin `letters` satırları) |
| Mektup kartının görünüşü | `scripts/ui/hud.gd` (`_build_letter`) |

Sürprizleri yakından görmek için Godot'ta `tests/life_shots.tscn` sahnesini aç ve **F6** bas.
Görüntüler Godot'un kullanıcı klasöründe `life` klasörüne kaydedilir.

## Son cila: telefonda akıcılık ve görev dengesi

Oyunun telefonda takılmadan akması için çizim yükü azaltıldı (Yıldızlı Vadi, orta kalitede ölçüldü):

| Ne | Önce | Sonra |
|---|---|---|
| Ekrandaki üçgen sayısı | ~9 milyon | ~3,9 milyon |
| Kare başına çizim çağrısı | ~580 | ~370 |
| Araba (tek başına) | ~300 çizim | ~85 çizim |
| Badem Çiçekleri köyü | 252 parça | 24 parça |

Neler yapıldı:
- Arabanın ve köy yapılarının hareket etmeyen parçaları tek parçada birleştirildi. Tekerlekler, direksiyon,
  göstergenin ibresi, sürücünün kolları ve yel değirmeninin kanatları ayrı kaldı, yine dönüyorlar
  (`scripts/world/mesh_util.gd` içindeki `merge_static`).
- Ağaçlar ikiye ayrıldı: arabaya yakın olanlar gölge düşürüyor, uzaktakiler düşürmüyor (`scripts/world/scenery.gd`).
- Yoldaki insanlar ve hayvanlar düşük ve orta kalitede daha az sayıda ve gölgesiz çiziliyor (`scripts/world/life.gd`).
- Ayarlar menüsündeki "Grafik kalitesi": **Akıcı** (eski ya da yavaş telefonlar), **Dengeli** (çoğu telefon), **Zengin** (güçlü telefonlar).

Görevler:
- 12 tablonun 36 görevi otomatik sürüşle baştan sona oynatıldı; hepsi süre dolmadan bitiyor.
- Sıkışan otomatik sürüş artık kendi kendine geri çıkıp başka yoldan deniyor.
- Lavanta'daki gizli beyaz irisler: süre 100 saniye, her iris 10 saniye kazandırıyor. Ok irise 70 metre
  yaklaşınca görünüyor; 15 saniye hiçbir iris bulunamazsa ok yine çıkıyor.
- Ayçiçeği, Badem ve Akdeniz teslimat görevlerine biraz daha süre eklendi; karga çarpınca 6 saniye gidiyor.

Küçük görsel düzeltmeler: orakçının elinde artık sapı yere inen, kavisli bıçaklı gerçek bir tırpan var;
kelebekler daha büyük, ışıktan bağımsız parlak renkte ve arabayla birlikte uçuyor; Akdeniz kayıkları kumun
üstünde duruyor; bitiş kartı çıkınca sürüş düğmeleri gizleniyor.

Kendin denemek istersen (bilgisayarda, terminalden):
- `godot --headless --fixed-fps 30 --path . res://tests/auto.tscn -- --level 10` : 11. tablonun görevlerini
  otomatik oynatır, her görev için `won` ya da `lost` yazar. `--mission 0` ile tek görev.
- `godot --path . res://tests/perf.tscn -- --level 0 --q 1` : o tablonun çizim ve üçgen sayısını yazar.

## Neyi nereden değiştirirsin

| Ne | Dosya |
|---|---|
| Arabaların boyu, kaputu, çamurlukları, tavanı | `scripts/car/car_builder.gd` (en üstteki `specs()` listesi) |
| Arabaların gövde şekli kuralları | `scripts/car/car_shape.gd` |
| Araba renkleri ve adları | `scripts/autoload/game_data.gd` (`_define_cars`) |
| Boya, fırça darbeleri, krom ve cam görünümü | `shaders/car_paint.gdshader`, `car_chrome.gdshader`, `car_glass.gdshader` |
| 12 bölge: renkler, saat, hava, görevler | `scripts/autoload/regions.gd` |
| Her bölgenin gerçek tablosu, ufuk çizgisi, parıltısı | `scripts/autoload/paintings.gd`, resimler `assets/paintings/` |
| Tablodan dünyaya giriş efekti | `scripts/ui/painting_intro.gd`, `shaders/intro_painting.gdshader` |
| Tabloya ait yapılar (kayıklar, kavaklar, değirmenler) | `scripts/world/village.gd` |
| Gökyüzü (Yıldızlı Gece girdapları, yıldızlar, ay) | `shaders/sky.gdshader`, yerleşim: `scripts/world/world_env.gd` (`_sky_layout`) |
| Ekranı fırça darbeleriyle yeniden boyayan efekt | `shaders/brush_post.gdshader` (`dab_px` darbe boyu) |
| Sürüş, geri gitme, uçma, kolay sürüş yardımı | `scripts/car/driver.gd` |
| Ekran düğmelerinin yeri | `scripts/ui/touch_controls.gd` |
| Otomatik sürüş (yol bulma) | `scripts/car/autopilot.gd` |
| Hangi bölgede hangi kuş ve doğa sesi | `scripts/autoload/sound.gd` (en üstteki `NATURE` listesi) |
| Müziklerin anahtarı, hızı, çalgıları; kuş ötüşleri | `tools/make_sounds.py` (`SONGS` listesi) |
| Hikâye metinleri | `scripts/autoload/regions.gd` (her bölgenin hikâye satırları) |

Bir dosyayı değiştirip kaydettikten sonra ▶ ile yeniden başlatman yeter. Bir şey bozulursa
zip'ten o dosyanın eski hâlini geri kopyalayabilirsin.

Arabaları yakından görmek için: Godot'ta `tests/cars.tscn` sahnesini aç ve **F6** (bu sahneyi çalıştır) bas.
Görüntüler Godot'un kullanıcı klasöründe `cars` klasörüne kaydedilir.

Daha fazla ayrıntı (görsel kurallar, APK çıkarmak istersen adımlar): `BENIOKU.md` ve `docs/DUNYA_SANAT_KITABI.md`.


## Telefon için hızlandırma ve tarayıcı sürümü (15 Aralık)

Telefonda oyun yavaş geldiği için Akıcı kalite baştan ele alındı.

| Ölçü (kare başına) | Önce (telefonun eski varsayılanı Dengeli) | Şimdi (Akıcı) |
|---|---|---|
| Çizilen üçgen | 3,9 - 5,0 milyon | 0,45 - 0,57 milyon |
| Sahnedeki model üçgeni | 2,1 - 4,3 milyon | 0,29 - 0,57 milyon |
| Arabanın çizim sayısı | 66 | 38 |
| Fırça efekti | dokuz okumalı darbe döngüsü + küçültülmüş ekran dokusu | tek katlı darbe, yedi okuma |
| Ekran çözünürlüğü | telefonun tam çözünürlüğü | 720 satırlık tuval, ekrana büyütülür |

Yapılanlar:
- Ağaç, çalı, kaya, saman, ev, inek, koyun, at ve yürüyen insanlar için sade (az köşeli) modeller; uzak katmanlar bunlarla çizilir.
- Evler Akıcı'da panjur ve yan pencere yerine tek parça ile çizilir.
- Düz renkli parçalar rengi köşelere yazılarak birleştirilir (`MeshUtil.merge_static`): araba, köy, fenerler, kafe.
- Gösterge ibreleri yalnız araç içinden bakınca çizilir.
- Akıcı'da `shaders/brush_post_lite.gdshader` kullanılır, kenar yumuşatma kapalı, bütün ekran 720 satırda çizilir.
- Telefonda (uygulama ya da tarayıcı) ilk açılış Akıcı'dır; eski kurulumdan gelen telefon bir kereliğine Akıcı'ya geçer, sonra oyuncunun seçimi korunur (`GameData.PERF_VERSION`).
- Tablo resimleri kayıplı WebP olarak paketlenir (17 MB yerine 3,5 MB).

Tarayıcı sürümü:
- Dışa aktarım ayarı "Web" (tek iş parçacıklı, Compatibility çizici). Kabuk sayfası `web/shell.html` (Türkçe yükleme ekranı, telefonda Tam ekran düğmesi).
- `godot --headless --path . --export-release "Web" build/web/index.html`, ardından `web/_headers`, `web/netlify.toml`, `web/NETLIFY_YUKLEME.md` aynı klasöre kopyalanır.
- Yükleme adımları `web/NETLIFY_YUKLEME.md` içinde.

Denemeler: `tests/tris.tscn` (üçgen sayısı), `tests/perf.tscn -- --dump game,car --brief` (parça sayısı), `tests/q_shots.tscn` (aynı yerden kalite karşılaştırması).

## Net araba, tablo dokulu dünya ve gerçek motor sesi (15 Aralık akşam)

- Ekranın üstüne binen bulanık fırça katmanı kaldırıldı. Dünyanın tablo dokusu artık her nesnenin kendi malzemesinde: yollar, tarlalar, evler, ağaçlar ve sürprizler `shaders/painted_obj.gdshader`, `shaders/ground.gdshader` ve `shaders/vg_paint.gdshaderinc` ile fırça darbeli görünür.
- Arabalar tablo dokusu almaz: `scripts/car/car_builder.gd` içinde `merge_static(..., false)` arabayı gerçekçi bırakır. Boya `shaders/car_paint.gdshader` içinde: parlak cila, metal pul ve gerçekçi yansıma.
- Ayarlardaki "Tablo görünümü" düğmesi dünyadaki fırça darbelerini açıp kapatır (global shader değeri `g_brush`).
- Motor sesi `scripts/autoload/sound.gd` içinde: 5 vitesli otomatik kutu, devir 850 ile 4600 arası. Vites geçişinde devir düşer ve kısa bir vites sesi duyulur. Ses düzeyini `ENGINE_GAIN` değiştirir (şimdi 0,55).
- Göstergedeki ibre artık motor devrini gösterir.
- Tam ekran son işlem kalktığı için telefonda her karede bir geçiş eksik; oyun aynı ya da biraz daha hızlı çalışır.
