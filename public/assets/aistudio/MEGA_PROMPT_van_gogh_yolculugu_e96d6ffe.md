# MEGA PROMPT: Van Gogh Yolculuğu

Sen deneyimli bir oyun geliştiricisi ve tasarımcısısın. Aşağıda anlatılan oyunu, ekteki zip'teki Godot 4 / GDScript kodunu temel alarak geliştireceksin. Zip'te haritaların (12 bölge), arabaların (5 klasik kupe) ve sürüş mekaniğinin bütün kodu ve bölgelerin dayandığı 12 tablo resmi var. Müzik ve ses dosyaları boyut yüzünden zip'te yok; ses kodu (`scripts/autoload/sound.gd`) duruyor.

Her şeyi bu belgedeki kurallara göre yap. Bir kural kodla çelişirse bu belge geçerlidir.

---

## 1. Oyunun özü

**Van Gogh Yolculuğu**, Van Gogh tablolarının içinde klasik bir arabayla yapılan huzurlu, rekabetsiz bir sürüş oyunudur. Kaza, ceza, can kaybı, düşman yok. Oyuncu tablonun içinde gezer, küçük görevleri yapar, manzarayı izler, fotoğraf çeker.

- **Hedef kitle:** her yaş. 5 yaşındaki bir çocuk da, büyükanne de rahatça oynayabilmeli.
- **His:** sakin, şiirsel, merak uyandıran. "Bir tablonun içinde araba sürüyorum" hissi.
- **Platform:** Android telefon (APK) ve tarayıcı (mobil web ve masaüstü). Dikey ve yatay ekranın ikisi de tam desteklenir.

## 2. En önemli görsel kural: dünya tablo, araba gerçek

- **Dünya tablo dokusundadır:** yollar, arazi, tarlalar, çiçekler, ağaçlar, evler, insanlar, hayvanlar, dağlar, su ve gökyüzü Van Gogh'un kısa, kıvrımlı, kalın fırça darbeleriyle boyanmış görünür. Renk canlıdır, siyah yoktur; karanlık yerler lacivert, mor ve koyu yeşildir.
- **Araba gerçekçi ve nettir:** arabaya fırça efekti, boya dokusu ya da tablo filtresi uygulanmaz. Gerçekçi metal boya, krom tampon ve jantlar, cam, farlar. Krom gökyüzünü yansıtabilir ama araba net kalır.
- **Ekranın tamamına bulanıklık yok:** ekranın üstünde ya da tamamında bulanıklaştırma, sis filtresi veya tüm görüntüyü boyayan bir son efekt olmasın. Tablo hissi efektten değil, dokulardan ve objelerin kendisinden gelir.
- **Dünya 360 derece doludur:** her yöne bakınca boş alan kalmaz. Üç katman: yakın (çiçek, çimen, taş, yol), orta (ağaç, ev, insan, hayvan), uzak (dağ halkaları, deniz, ufuk).
- **Gökyüzü:** her bölgenin gökyüzü o bölgenin dayandığı gerçek Van Gogh tablosundan gelir; girdaplı, fırça darbeli, her yönde kesintisiz döner.

## 3. On iki bölge (harita)

Her bölge gerçek bir Van Gogh tablosundan kurulur. Bölüme girerken tablo ekranı kaplar, sonra fırça darbelerine dağılıp oyuncuyu içine alır.

| # | Bölge | Dayandığı tablo | Saat ve hava | Öne çıkanlar |
|---|---|---|---|---|
| 1 | Yıldızlı Vadi | Yıldızlı Gece (1889) | Yıldızlı gece | girdaplı lacivert gök, alev gibi selviler, uzakta köy |
| 2 | Altın Ayçiçeği Tarlaları | Ekici (1888) | Altın saat | yol kenarında sık ayçiçeği, inek ve at |
| 3 | Kafe Sokakları | Gece Kafe Terası (1888) | Gece, ıslak parke | sarı tenteli kafe, fenerler, şemsiyeli insanlar |
| 4 | Nehir Kıyısı Düşleri | Rhône Üzerinde Yıldızlı Gece (1888) | Mavi saat | yansımalı nehir, taş köprüler, koyunlar |
| 5 | Badem Çiçeği Kıyısı | Pembe Şeftali Ağacı (1888) | Güneşli sabah | turkuaz deniz, uçuşan yapraklar, martılar |
| 6 | Altın Buğday Tarlaları | Kargalı Buğday Tarlası (1890) | Fırtına öncesi | dalgalanan buğday, karga sürüleri, tozlu yol |
| 7 | Sonbahar Orman Yolu | Gün Batımında Kavak Yolu (1884) | Sisli sabah | kızıl yapraklar, ışık huzmeleri |
| 8 | Akdeniz Köyü | Saintes-Maries Kumsalında Kayıklar (1888) | Öğle güneşi | beyaz evler, mavi panjurlar, kıyıda kayıklar |
| 9 | Dağ Geçidi | Selvili Buğday Tarlası (1889) | Gün doğumu | keskin virajlar, sisli zirveler, çamlar |
| 10 | Montmartre Değirmenleri | Le Moulin de Blute-Fin (1886) | Bulutlu, çisenti | tepede yel değirmenleri, ıslak yol |
| 11 | Lavanta ve İris Düşleri | Arles'da Çiçekli Bahçe (1888) | Pastel gün batımı | mor sıralar, iris kümeleri |
| 12 | Karla Boyanmış Köy | Karlı Manzara (1888) | Hafif kar | sıcak pencereler, karlı damlar |

Her bölgenin kendi altı renkli paleti, saati, havası (yağmur, kar, sis, toz), mimarisi ve bitki örtüsü vardır (`scripts/autoload/regions.gd`).

## 4. Arabalar

Beş klasik kupe (1950-1980 arası), her biri gerçekçi modellenmiş:

1. **Mavi Kırlangıç:** küçük, alçak spor kupe.
2. **Altın Pars:** uzun kaputlu, kabarık çamurluklu ellili, telli jantlar.
3. **Kırmızı Gezgin:** akan arka hatlı uzun yol kupesi.
4. **Gümüş Zarafet:** altmışların büyük gran turizmosu, krom ızgara.
5. **Turkuaz Kupe:** ferah camlı şık aile arabası.

Direksiyonda şapkalı Vincent oturur. Arabalar menüdeki garajdan seçilir.

## 5. Sürüş mekaniği (en kritik bölüm)

Sürüş çok kolay ve affedici olmalı:

- **Sadece gaz:** vites düğmesi yok. Gaza basınca araba ileri gider.
- **Geri gitmek:** gaza art arda iki kez dokununca araba geri gider (geri hız en fazla yaklaşık 25 km/sa).
- **Sol ve sağ:** iki yön tuşu. Direksiyon yumuşaktır; bırakınca araba kendiliğinden yola döner.
- **Sakin hız:** yolda en fazla yaklaşık 86 km/sa, tarlada daha yavaş.
- **Takılmak yok:** ağaçlara, evlere ve engellere çarpınca araba durmaz, yanlarından kayarak geçer.
- **Uçma:** UÇ düğmesine basınca araba yumuşakça havalanır (yaklaşık 21 metre), bir daha basınca iner. Havada da aynı tuşlarla yönlendirilir.
- **Ek:** otomatik sürüş (araba yolu kendisi izler), sabit hız, korna, el freni, 7 kamera açısı (takip, alçak, araç içi, kaput, kuş bakışı vb.), fotoğraf modu.
- **Klavye (masaüstü):** W/S gaz ve fren, A/D direksiyon, Boşluk el freni, V kamera, P fotoğraf, C sabit hız, H korna, M ses, Esc mola.

## 6. Dokunmatik kontroller ve ekran düzeni

- Tuşlar küçük ve sade olmalı, ekranı kapatmamalı.
- **Dikey ekran:** hız göstergesi en altta ortada; yön tuşları solda, GAZ sağda. Diğer tuşlar iki sıra halinde.
- **Yatay ekran:** tuşlar tek sırada, yol olabildiğince geniş görünür.
- Hiçbir tuş başka bir tuşun üstüne binmez. Farklı telefon boyutlarında (küçük, orta, büyük, tablet) denenir.

## 7. Ses

- **Motor sesi gerçekçi ama çok kısık:** müziğin altında kalır.
- **Vites geçişleri ve devir belli olur:** hızlanırken devir yükselir, vites atınca devir düşer ve bu duyulur.
- Her bölgenin kendi sakin müziği var; kuş cıvıltıları, kriket, rüzgâr, dere, deniz, kafe uğultusu, kilise çanı gibi doğa sesleri.
- Menüde ses aç/kapa ve ses düzeyi.

## 8. Oynanış içeriği

- **Görevler:** her bölgede üç görev, toplam 36. Örnek: yıldız tozu toplamak, çerçeveye girip manzara yakalamak, çiçek yaprağı toplamak, kahve götürmek. Her görevin süresi cömerttir; herkes süre dolmadan bitirebilmeli.
- **Hikâye modu:** Van Gogh'un hayatını anlatan 12 bölüm, her biri bir bölgeye bağlı. Bölüm sonunda Vincent'in mektuplarından kısa satırlar.
- **Canlı dünya:** yollarda tablolardaki insanlar, tarlalarda hayvanlar, kuş sürüleri, kelebekler, kayıklar.
- **Yol sürprizleri:** yolda küçük, hoş karşılaşmalar.
- **Bilgi kartı:** her bölümün başında o tablonun adı, yılı, nerede olduğu ve kısa, aydınlatıcı bir açıklama.
- **Galeri ve fotoğraf:** oyuncunun çektiği fotoğraflar kaydedilir.

## 9. Menüler

- Ana menüde en üstte büyük sarı **OYNA** düğmesi.
- Altında simgeli, renkli kareler: Hikâye, Tablo seçimi, Garaj, Galeri, Ayarlar, Nasıl oynanır.
- Her tablo için küçük manzara kartı. Düğmeler dokununca hafifçe zıplar.
- "Nasıl oynanır" kısa ve resimli: gaz, iki kez gaz = geri, sol/sağ, UÇ.
- Okuma bilmeyen bir çocuk bile simgelerden yolunu bulabilmeli.

## 10. Performans (telefon ve tarayıcı)

- Hedef: orta seviye bir Android telefonda ve telefon tarayıcısında akıcı oynanış.
- Her karede yaklaşık yarım milyon üçgeni ve 150 çizim çağrısını geçme.
- Ağaç, çiçek ve evlerde örnekleme (instancing / MultiMesh) ve mesafeye göre sadeleştirme kullan.
- Grafik kalitesi ayarı: Akıcı (telefonda varsayılan), Dengeli, Zengin.
- Tarayıcı sürümünde ilk açılış indirmesi olabildiğince küçük olsun.

## 11. Senden istenen

1. Zip'teki kodu oku ve yapıyı anla (`scripts/world` harita, `scripts/car` araba ve sürüş, `scripts/autoload/regions.gd` bölgeler).
2. Bu belgedeki kurallara uymayan yerleri bul ve düzelt; özellikle araba net ve gerçekçi, dünya tablo dokusunda, ekranda bulanıklık yok.
3. Sürüşü yukarıdaki kurallara göre kolay ve akıcı tut.
4. Değiştirdiğin her dosyayı ve nedenini kısa bir listeyle açıkla.
