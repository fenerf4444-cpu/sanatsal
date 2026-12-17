# Dünya Sanat Kitabı: Boyalı Dünyalar

Bu kitap, oyundaki her şeyin nasıl görünmesi gerektiğini anlatır. Amaç fotoğraf gerçekliği değil:
oyuncu, Post-Empresyonist bir yağlı boya tablonun içinde araba sürdüğünü hissetmeli.
Kodda karşılığı: `scripts/autoload/regions.gd` (bölge verisi), `shaders/` (görünüm).

## 1. Genel ilke

- Her yüzey boyanmış görünür: kalın fırça izi, görünür darbe yönü, tuval dokusu.
- Renk canlıdır, asla gri ve mat değildir. Gölge bile renklidir: mor, lacivert, zümrüt.
- Siyah kullanılmaz. Karanlık yerler lacivert, mor ve koyu yeşille boyanır (Van Gogh'un kafe gecesindeki gibi).
- Düz plastik çizgi film görünümü de yok, fotoğraf gerçekçi PBR de yok. Arası: boyalı, dokulu, ışıklı.
- Dünya 360 derece tamdır: öne, yanlara, arkaya, göğe ve yere bakınca boş yön kalmaz.
- Her sahnede üç katman vardır: yakın (çiçek, çimen, taş, yol), orta (ağaç, ev, insan, hayvan), uzak (dağ halkaları, deniz, ufuk).

## 2. Ana palet

| Renk | Kullanım |
|---|---|
| Kobalt ve lacivert | gece göğü, gölgeler, uzak dağlar |
| Altın sarısı ve krom sarısı | ayçiçeği, buğday, fener ışığı, güneş |
| Turkuaz ve gök mavisi | gündüz göğü, deniz, panjurlar |
| Zümrüt ve selvi yeşili | selviler, çimen, gölgeli yapraklar |
| Toprak tonları (okra, kızıl kahve) | toprak yol, damlar, tarlalar |
| Lavanta, mor, pembe | lavanta, badem çiçeği, akşam bulutları |

Her bölgenin kendi altı renkli paleti vardır (`palette`); galerideki tablolar bu paletten boyanır.

## 3. Fırça kuralları

- **Gökyüzü:** girdaplar ve uzun kıvrımlı darbeler, gök her yöne kesintisiz döner. Gece yıldızlar halkalı ışık topları, ay hilal. Gündüz bulutlar fırça kümeleri. Girdap gücü bölgeye göre (`swirl`).
- **Doğa:** selviler alev gibi yukarı kıvrılır, ağaç tepeleri yuvarlak boya kümeleri. Çiçekler tek tek görünür: ayçiçeği güneşe döner, buğday ve lavanta sıra sıra, gelincik serpiştirilmiş.
- **Yollar:** toprak yolda ortada çimen şeridi ve tekerlek izi; parke taşında taş taş darbe; ıslak yolda ışıkları yansıtan birikintiler; karlı yolda iki tekerlek izi.
- **Binalar:** sade hacimler, kalın kontur yok ama renk keskin: sarı duvar, mavi panjur, turuncu kiremit. Gece pencereler sıcak sarı yanar.
- **Su:** akış yönünde yatay darbeler, kıyıda köpük, gece fenerlerin altın yansıması.
- **Arabalar:** 1960 ile 1980 arası klasik kupeler, yuvarlak hatlar, krom tampon ve jant. Boyaları dünyayla uyumlu: kobalt, altın, kırmızı, gümüş, turkuaz. Krom gökyüzünün renklerini yansıtır.
- **Ekranın tamamı:** son katmanda fırça akışı, kalın boya kabartması (impasto), tuval dokusu, hafif kenar karartması. Bölüme girerken görüntü boş tuvalin üstüne fırça darbeleriyle boyanarak belirir.

## 4. On iki bölge

| Bölge | Yer ve yıl | Saat ve hava | Mimari | Bitki | Hikâye bölümü |
|---|---|---|---|---|---|
| Yıldızlı Vadi | Saint-Rémy, Haziran 1889 | Yıldızlı gece | stone | grass | 9 |
| Altın Ayçiçeği Tarlaları | Arles, Ağustos 1888 | Altın saat | stone | sunflower | 5 |
| Kafe Sokakları | Arles, Eylül 1888 | Gece, ıslak parke taşları | cafe | grass | 6 |
| Nehir Kıyısı Düşleri | Arles, Rhône kıyısı, 1888 | Mavi saat | town | grass | 7 |
| Badem Çiçeği Kıyısı | Saint-Rémy, Şubat 1890 | Güneşli sabah | white | poppy | 11 |
| Altın Buğday Tarlaları | Auvers-sur-Oise, Temmuz 1890 | Fırtına öncesi | farm | wheat | 12 |
| Sonbahar Orman Yolu | Nuenen, Kasım 1885 | Sisli sabah | farm | grass | 1 |
| Akdeniz Köyü | Saintes-Maries-de-la-Mer, Haziran 1888 | Öğle güneşi | white | poppy | 4 |
| Dağ Geçidi | Alpilles, Saint-Rémy, 1889 | Gün doğumu | stone | grass | 10 |
| Montmartre Değirmenleri | Paris, Montmartre, 1886 | Bulutlu gün, çisenti | town | grass | 2 |
| Lavanta ve İris Düşleri | Saint-Rémy, Mayıs 1889 | Pastel gün batımı | farm | lavender | 8 |
| Karla Boyanmış Köy | Arles, Şubat 1888 | Hafif kar yağışı | snow | none | 3 |

Ayrıntılar:

1. **Yıldızlı Vadi:** gece, girdaplı lacivert gök, alev gibi selviler, uzakta tepeler ve küçük köy.
2. **Altın Ayçiçeği Tarlaları:** altın saat, yol iki yanında sık ayçiçeği, çınar ve kavak, inek ve at.
3. **Kafe Sokakları:** gece, ıslak parke taşı, sarı tenteli kafe, fenerler, şemsiyeli insanlar.
4. **Nehir Kıyısı Düşleri:** mavi saat, yansımalı nehir, taş köprüler, koyunlar.
5. **Badem Çiçeği Kıyısı:** sabah, turkuaz deniz, beyaz badem çiçekleri, uçuşan yapraklar, martılar.
6. **Altın Buğday Tarlaları:** fırtına öncesi, dalgalanan buğday, karga sürüleri, ağır bulutlar, tozlu yol.
7. **Sonbahar Orman Yolu:** sisli sabah, turuncu ve kızıl yapraklar, ışık huzmeleri, düşen yapraklar.
8. **Akdeniz Köyü:** öğle, beyaz evler, mavi panjurlar, zeytin ağaçları, deniz kıyısı.
9. **Dağ Geçidi:** gün doğumu, keskin virajlar, sisli zirveler, çam ağaçları.
10. **Montmartre Değirmenleri:** Le Moulin de Blute-Fin gibi bulutlu, çiseleyen bir gün; tepede iki yel değirmeni, ıslak yol.
11. **Lavanta ve İris Düşleri:** pastel gün batımı, mor sıralar, iris kümeleri.
12. **Karla Boyanmış Köy:** hafif kar, sıcak pencereler, karlı damlar, çamlar.

## 5. Kamera açıları (görüntü panoları)

Her bitmiş bölge için on iki açı: ön, sol, sağ, arka, gök, yüksek takip, alçak yol, araç içi,
kaput, kuş bakışı, sinematik viraj, çevre ayrıntısı. 4x3 pano ve her açının ayrı görüntüsü,
yazısız. Çekim sahnesi: `tests/panels.tscn`.

## 6. Kalite denetimi

- Gökyüzü her yönde boyalı mı, boş ya da düz renk yön var mı?
- Yakın, orta, uzak katmanların üçü de görünüyor mu?
- Renkler canlı mı, gri ve soluk alan var mı?
- Gece sahnelerinde siyah yerine lacivert ve mor mu var?
- Araba dünyanın renklerini yansıtıyor mu, plastik görünüyor mu?
- Görüntüde yazı, logo, filigran var mı? (Olmamalı.)
- Telefonda akıcı mı? Kalite kademesi: Akıcı, Dengeli, Zengin.
