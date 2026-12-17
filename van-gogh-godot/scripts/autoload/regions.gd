class_name Regions
extends RefCounted
## On iki boyalı bölge. Her bölgenin kendi saati, havası, gökyüzü, yolu, bitki örtüsü,
## mimarisi, suyu, dağları, insanları, hayvanları ve üç görevi var.
## Ayrıntılı sanat kuralları: docs/DUNYA_SANAT_KITABI.md
##
## Alanların kısa anlamı:
##  veg      : yol kenarı bitkisi (sunflower, wheat, lavender, iris, grass, poppy, none)
##  trees    : [[tür, ağırlık], ...]  tür: cypress, plane, olive, blossom, autumn, pine, poplar
##  arch     : köy evlerinin üslubu (stone, white, town, snow, farm, cafe)
##  water    : 0 yok, 1 nehir (köprülerle), 2 kıyı (yolun bir yanı deniz)
##  amp      : tepelerin yüksekliği, curve: yolların kıvrımı
##  road_style: 0 toprak, 1 parke taşı, 2 ıslak koyu yol, 3 karlı toprak
##  mount    : [yakın dağ rengi, uzak dağ rengi, yükseklik]
##  swirl    : gökyüzündeki girdapların gücü, cloud: bulut miktarı


static func all() -> Array[Dictionary]:
	var R: Array[Dictionary] = []
	# 1 ------------------------------------------------------------ Yıldızlı Vadi
	R.append({
		"key": "starry", "village": "stremy", "name": "Yıldızlı Vadi", "year": "Saint-Rémy, Haziran 1889",
		"tod": "Yıldızlı gece", "chapter": 9,
		"story": "Vincent, Saint-Rémy'deki hastanenin penceresinden şafaktan önce gökyüzünü izliyor. Gündüz o göğü hafızasından boyayacak.",
		"letters": ["Sevgili Theo, bu gece gökyüzü hiç olmadığı kadar canlı. Yıldızlar sanki dönüyor.", "Selviler bir alev gibi yükseliyor. Onları gökle birlikte boyamak istiyorum.", "Sabah olunca bu göğü hatırlayarak tuvale geçireceğim. Gece de renklerle dolu."],
		"fact": "Yıldızlı Gece'yi Saint-Rémy'deki odasının penceresinden gördüğü manzaradan yola çıkarak boyadı; köyü ve selviyi hayal gücüyle ekledi.",
		"light": 0.55, "sun": Color("b4c8ff"), "sun_height": 0.5, "sun_az": 0.6,
		"zenith": Color("05136e"), "horizon": Color("2050c8"), "fog_density": 0.004,
		"ground_low": Color("1d4a3e"), "ground_high": Color("3a7a5e"), "road": Color("5a6478"),
		"flower": Color("7aa8ff"), "stem": Color("2a5a3a"), "veg": "grass", "veg_density": 0.5,
		"trees": [["cypress", 3.0], ["olive", 1.0]], "tree_density": 0.55,
		"arch": "stone", "village_rate": 0.35, "water": 0, "amp": 1.3, "curve": 14.0, "road_style": 0,
		"mount": [Color("10306e"), Color("1a2a80"), 60.0], "swirl": 1.0, "cloud": 0.3,
		"starry": 1.0, "night": true, "lamps": true,
		"people": ["walker"], "animals": [], "birds": 0.0,
		"amb": {"birds": 0.0, "crickets": 1.0, "wind": 0.4, "night": true},
		"palette": [Color("05136e"), Color("2147c8"), Color("4f8cff"), Color("ffd83a"), Color("fff3a0"), Color("14502e")],
		"missions": [
			{"type": "collect", "title": "Yıldız tozu", "intro": "Gökyüzü dönüyor, selviler alev gibi. Köyün ışıkları arasında 8 yıldız tozunu topla.",
				"goal": 8, "time": 220.0, "color": Color("fff07a"), "item": "yıldız tozu"},
			{"type": "frames", "title": "Selvilerin arasından", "intro": "Altın çerçeveler yolun kıvrımlarına dizildi. 7 çerçeveden sırayla geç, tablonun içine dal.",
				"goal": 7, "time": 150.0, "color": Color("ffd23a"), "item": "çerçeve"},
			{"type": "photo", "title": "Pencereden göğe", "intro": "Vincent'in sabaha karşı göğü izlediği 3 bakış noktasını bul. Şövalenin yanında dur ve fotoğraf çek.",
				"goal": 3, "time": 240.0, "color": Color("9ad8ff"), "item": "manzara"},
		],
	})
	# 2 ------------------------------------------------------------ Altın Ayçiçeği Tarlaları
	R.append({
		"key": "sunflowers", "village": "arles", "name": "Altın Ayçiçeği Tarlaları", "year": "Arles, Ağustos 1888",
		"tod": "Altın saat", "chapter": 5,
		"story": "Gauguin gelecek. Vincent onun odasını ayçiçeği tablolarıyla süslemek istiyor, çiçekler solmadan hızlı boyamalı.",
		"letters": ["Sevgili Theo, ayçiçekleri güneşe dönmüş. Sarının bu kadar çok tonu olduğunu bilmiyordum.", "Gauguin gelmeden odasını çiçeklerle doldurmak istiyorum. Çabuk boyamalıyım.", "Sarı Ev artık güneş gibi parlıyor. Burada bir ressamlar evi kurabiliriz."],
		"fact": "Van Gogh, Arles'taki Sarı Ev'i arkadaşı Gauguin'in odasını süslemek için ayçiçeği tablolarıyla donattı. Ağustos 1888'de bu seriden dört resim yaptı.",
		"light": 1.2, "sun": Color("ffc27a"), "sun_height": 0.2, "sun_az": 0.9,
		"zenith": Color("1d5fe0"), "horizon": Color("ffb24a"), "fog_density": 0.0035,
		"ground_low": Color("4a9a18"), "ground_high": Color("e8c21e"), "road": Color("d89a52"),
		"flower": Color("ffc400"), "stem": Color("3f8a1c"), "veg": "sunflower", "veg_density": 1.0,
		"trees": [["plane", 2.0], ["cypress", 1.0], ["poplar", 1.0]], "tree_density": 0.3,
		"arch": "stone", "village_rate": 0.3, "water": 0, "amp": 1.0, "curve": 10.0, "road_style": 0,
		"mount": [Color("5a7ac8"), Color("8aa0e0"), 30.0], "swirl": 0.45, "cloud": 0.6,
		"people": ["walker", "farmer"], "animals": ["cow", "horse"], "birds": 1.0,
		"amb": {"birds": 1.0, "crickets": 0.2, "wind": 0.3},
		"palette": [Color("1f5fd0"), Color("ffcc12"), Color("ff9f12"), Color("6fb21c"), Color("ffe680"), Color("f26b12")],
		"missions": [
			{"type": "collect", "title": "Boya damlaları", "intro": "Arles'ta güneş batıyor. Sarı Ev'in önünden geçip tarladaki 12 parlak boya damlasını topla.",
				"goal": 12, "time": 180.0, "color": Color("ffc61a"), "item": "boya damlası"},
			{"type": "deliver", "title": "Gauguin'in odası", "intro": "Tarladan 5 demet ayçiçeği topla ve her birini Sarı Ev'e götür. Çiçekler solmadan yetiştir.",
				"goal": 5, "time": 280.0, "color": Color("ffb000"), "item": "demet"},
			{"type": "frames", "title": "Altın yol", "intro": "Ayçiçeklerinin arasındaki 8 altın çerçeveden sırayla geç.",
				"goal": 8, "time": 140.0, "color": Color("ffd23a"), "item": "çerçeve"},
		],
	})
	# 3 ------------------------------------------------------------ Fransız Kafe Sokakları
	R.append({
		"key": "cafe", "village": "cafe", "name": "Kafe Sokakları", "year": "Arles, Eylül 1888",
		"tod": "Gece, ıslak parke taşları", "chapter": 6,
		"story": "Forum Meydanı'nda kafenin sarı ışığı sokağa taşıyor. Vincent siyah kullanmadan bir gece resmi yapmaya karar veriyor.",
		"letters": ["Sevgili Theo, gece gündüzden daha zengin renklerle dolu.", "Kafenin sarı ışığı parke taşlarına düşüyor. Hiç siyah kullanmadan boyuyorum.", "Üstümüzde mavi bir gök, yıldızlar çiçek gibi. Bu gece resmi beni çok mutlu etti."],
		"fact": "Kafe Terası, Van Gogh'un yıldızlı gökyüzünü gösteren ilk tablosu. Kardeşine siyahı hiç kullanmadan, maviyle, morla ve yeşille bir gece boyadığını yazdı.",
		"light": 0.38, "sun": Color("a8b8ff"), "sun_height": 0.45, "sun_az": 0.4,
		"zenith": Color("0a2088"), "horizon": Color("2a4ac0"), "fog_density": 0.005,
		"ground_low": Color("2c4a58"), "ground_high": Color("4a6a62"), "road": Color("d8a050"),
		"flower": Color("ffb01e"), "stem": Color("1f5a3a"), "veg": "grass", "veg_density": 0.25,
		"trees": [["plane", 2.0]], "tree_density": 0.25,
		"arch": "cafe", "village_rate": 0.9, "water": 0, "amp": 0.35, "curve": 4.0, "road_style": 1,
		"mount": [Color("1a2a7a"), Color("25358a"), 18.0], "swirl": 0.6, "cloud": 0.2,
		"starry": 0.7, "night": true, "lamps": true, "on_road": true, "cafe": true, "wet": 0.6,
		"people": ["walker", "cafe"], "animals": [], "birds": 0.0,
		"amb": {"birds": 0.0, "crickets": 0.5, "wind": 0.2, "night": true, "cafe": true},
		"palette": [Color("0a2088"), Color("ffb51e"), Color("ffd85a"), Color("1f8a5a"), Color("a0601e"), Color("ffffff")],
		"missions": [
			{"type": "collect", "title": "Altın ışıklar", "intro": "Gece kafenin sarı ışığı sokağı ısıtıyor. Fenerlerin altındaki 10 altın ışığı topla.",
				"goal": 10, "time": 200.0, "color": Color("ffca2a"), "item": "altın ışık", "on_road": true},
			{"type": "deliver", "title": "Kahve servisi", "intro": "Kafeden aldığın 4 sıcak kahveyi sokaktaki misafirlere götür.",
				"goal": 4, "time": 220.0, "color": Color("ffdc8a"), "item": "kahve", "from_home": true},
			{"type": "photo", "title": "Gece resmi", "intro": "Kafenin en güzel göründüğü 3 köşeyi bul, dur ve fotoğraf çek.",
				"goal": 3, "time": 240.0, "color": Color("ffe28a"), "item": "manzara"},
		],
	})
	# 4 ------------------------------------------------------------ Nehir Kıyısı Düşleri
	R.append({
		"key": "riverside", "village": "", "name": "Nehir Kıyısı Düşleri", "year": "Arles, Rhône kıyısı, 1888",
		"tod": "Mavi saat", "chapter": 7,
		"story": "Rhône'un üstünde gaz lambalarının ışığı titriyor. Vincent kıyıya şövalesini kuruyor, suyun yansımalarını boyamak istiyor.",
		"letters": ["Sevgili Theo, Rhône'un üstünde lambaların ışığı titriyor.", "Suya düşen her ışık ayrı bir fırça darbesi gibi.", "Kıyıda yürüyen çifti de tabloya koydum. Gece yalnız değil."],
		"fact": "Van Gogh 1888 baharında Arles yakınındaki Langlois asma köprüsünü birkaç kez boyadı. Eylülde de Rhône Üzerinde Yıldızlı Gece'yi yaptı.",
		"light": 0.75, "sun": Color("c8b8ff"), "sun_height": 0.06, "sun_az": 2.4,
		"zenith": Color("10308a"), "horizon": Color("e8a070"), "fog_density": 0.004,
		"ground_low": Color("2a6a4a"), "ground_high": Color("8aa84a"), "road": Color("b89a72"),
		"flower": Color("ffd23a"), "stem": Color("2f6a2a"), "veg": "grass", "veg_density": 0.6,
		"trees": [["poplar", 2.0], ["plane", 1.5], ["cypress", 0.5]], "tree_density": 0.4,
		"arch": "town", "village_rate": 0.4, "water": 1, "amp": 0.7, "curve": 8.0, "road_style": 0,
		"mount": [Color("2a3a8a"), Color("5a5aa8"), 24.0], "swirl": 0.55, "cloud": 0.5,
		"lamps": true, "starry": 0.35,
		"people": ["walker"], "animals": ["sheep"], "birds": 0.6,
		"amb": {"birds": 0.5, "crickets": 0.6, "wind": 0.3, "water": 1.0},
		"palette": [Color("10308a"), Color("2a6ad8"), Color("ffd23a"), Color("e8a070"), Color("2a6a4a"), Color("fff0c0")],
		"missions": [
			{"type": "frames", "title": "Köprüden köprüye", "intro": "Nehrin iki yakasındaki 8 altın çerçeveden sırayla geç. Köprüleri kullan.",
				"goal": 8, "time": 170.0, "color": Color("ffd23a"), "item": "çerçeve"},
			{"type": "collect", "title": "Suya düşen ışıklar", "intro": "Kıyı boyunca 10 ışık yansımasını topla.",
				"goal": 10, "time": 200.0, "color": Color("9ad8ff"), "item": "yansıma"},
			{"type": "photo", "title": "Langlois köprüsü", "intro": "Nehri en güzel gören 3 bakış noktasını bul ve fotoğraf çek.",
				"goal": 3, "time": 240.0, "color": Color("fff0c0"), "item": "manzara"},
		],
	})
	# 5 ------------------------------------------------------------ Badem Çiçeği Kıyısı
	R.append({
		"key": "almond", "village": "almond", "name": "Badem Çiçeği Kıyısı", "year": "Saint-Rémy, Şubat 1890",
		"tod": "Güneşli sabah", "chapter": 11,
		"story": "Theo'nun oğlu doğdu, adı Vincent. Amcası ona mavi gök önünde çiçek açmış badem dallarını boyuyor. Yol, bir düşteki kıyıya iniyor.",
		"letters": ["Sevgili Theo, küçük Vincent için bir tablo yapıyorum.", "Badem dalları mavi gökte çiçek açtı. Bahar her şeye yeniden başlamak demek.", "Bu tabloyu yatağının üstüne asarsınız. Her sabah çiçekleri görsün."],
		"fact": "Badem Çiçekleri'ni yeğeni Vincent Willem'in doğumu için yaptı. Mavi gök önündeki çiçekli dallar yeni bir hayatı anlatıyordu.",
		"light": 0.92, "sun": Color("fff0d8"), "sun_height": 0.45, "sun_az": 0.3,
		"zenith": Color("1a7fd8"), "horizon": Color("8fd0ee"), "fog_density": 0.0022,
		"ground_low": Color("3a8a3e"), "ground_high": Color("8cc05a"), "road": Color("c8a676"),
		"flower": Color("fff2f8"), "stem": Color("3f9a2a"), "veg": "poppy", "veg_density": 0.6,
		"trees": [["blossom", 4.0], ["olive", 1.0]], "tree_density": 0.6,
		"arch": "white", "village_rate": 0.25, "water": 2, "amp": 1.2, "curve": 12.0, "road_style": 0,
		"mount": [Color("4a8ac8"), Color("9ac8f0"), 45.0], "swirl": 0.4, "cloud": 0.5,
		"blossom": true, "petals": true,
		"people": ["walker"], "animals": ["sheep"], "birds": 1.5,
		"amb": {"birds": 1.5, "crickets": 0.0, "wind": 0.5, "sea": 1.0},
		"palette": [Color("2f9bf0"), Color("7fd0ff"), Color("ffffff"), Color("ffa8c8"), Color("2e4a3a"), Color("d0f0ff")],
		"missions": [
			{"type": "collect", "title": "Uçuşan yapraklar", "intro": "Rüzgârda süzülen 14 pembe yaprağı yakala. Yapraklar yerinde durmuyor.",
				"goal": 14, "time": 210.0, "color": Color("ff6fa8"), "item": "çiçek yaprağı", "moving": true},
			{"type": "deliver", "title": "Yeğene hediye", "intro": "Çiçekli ağaçlardan 4 dal topla ve kıyıdaki eve götür.",
				"goal": 4, "time": 240.0, "color": Color("ffd0e0"), "item": "dal"},
			{"type": "frames", "title": "Kıyı yolu", "intro": "Denize bakan 8 çerçeveden sırayla geç.",
				"goal": 8, "time": 160.0, "color": Color("ffffff"), "item": "çerçeve"},
		],
	})
	# 6 ------------------------------------------------------------ Altın Buğday Tarlaları
	R.append({
		"key": "wheat", "village": "auvers", "name": "Altın Buğday Tarlaları", "year": "Auvers-sur-Oise, Temmuz 1890",
		"tod": "Fırtına öncesi", "chapter": 12,
		"story": "Auvers'te gökyüzü koyulaşıyor. Vincent dalgalanan buğdayların ve kargaların arasında geniş tuvallerine çalışıyor.",
		"letters": ["Sevgili Theo, gökyüzü koyulaşıyor ama tarlalar altın gibi.", "Buğdaylar rüzgârda dalgalanıyor, kargalar tarlanın üstünde dönüyor.", "Bu sonsuz tarlaları geniş tuvallere boyadım. Kırlar bana iyi geliyor."],
		"fact": "Kargalı Buğday Tarlası, Temmuz 1890'da Auvers'te yapıldı. Van Gogh bu tarlaları hem hüzünlü hem de kırın gücünü anlatan resimler olarak anlattı. Aynı ay, 37 yaşında hayatını kaybetti.",
		"light": 0.85, "sun": Color("ffdc9c"), "sun_height": 0.22, "sun_az": 1.2,
		"zenith": Color("10267e"), "horizon": Color("5c7fd6"), "fog_density": 0.006,
		"ground_low": Color("b08a14"), "ground_high": Color("ffc72c"), "road": Color("6f8a34"),
		"flower": Color("ffcf3a"), "stem": Color("c09a24"), "veg": "wheat", "veg_density": 1.0, "wheat": true,
		"trees": [["poplar", 1.0], ["plane", 1.0]], "tree_density": 0.12,
		"arch": "farm", "village_rate": 0.2, "water": 0, "amp": 1.0, "curve": 9.0, "road_style": 0,
		"mount": [Color("2a4fa0"), Color("3a5ab8"), 20.0], "swirl": 0.8, "cloud": 0.9,
		"crows": 40, "dust": true,
		"people": ["farmer"], "animals": ["horse"], "birds": 0.0,
		"amb": {"birds": 0.0, "crickets": 0.0, "wind": 0.9, "crows": true},
		"palette": [Color("10267e"), Color("2a4fc4"), Color("ffc12e"), Color("e08a14"), Color("16181a"), Color("5e9a2a")],
		"missions": [
			{"type": "collect", "title": "Mavi fırça izleri", "intro": "Kargalara çarpmadan 10 mavi fırça izini bul. Her çarpışma 6 saniye götürür.",
				"goal": 10, "time": 200.0, "color": Color("4f86ff"), "item": "fırça izi"},
			{"type": "frames", "title": "Üç yol", "intro": "Tarlanın içinden geçen 8 çerçeveyi fırtına başlamadan geç.",
				"goal": 8, "time": 150.0, "color": Color("ffd23a"), "item": "çerçeve"},
			{"type": "photo", "title": "Geniş tuval", "intro": "Tarlanın en geniş göründüğü 3 noktayı bul ve fotoğraf çek.",
				"goal": 3, "time": 240.0, "color": Color("ffe28a"), "item": "manzara"},
		],
	})
	# 7 ------------------------------------------------------------ Sonbahar Orman Yolu
	R.append({
		"key": "autumn", "village": "poplars", "name": "Sonbahar Orman Yolu", "year": "Nuenen, Kasım 1885",
		"tod": "Sisli sabah", "chapter": 1,
		"story": "Hollanda'da, babasının papaz evinin yakınında. Vincent henüz koyu toprak renkleriyle çalışıyor ama sonbahar ona turuncunun ve kızılın gücünü gösteriyor.",
		"letters": ["Sevgili Theo, sonbahar burada bambaşka. Ağaçlar turuncu, kızıl, altın.", "Henüz koyu renklerle çalışıyorum ama bu yaprakların ışığı beni değiştiriyor.", "Kavaklı yolda yürüyen köylüleri çizdim. Sade insanları boyamayı seviyorum."],
		"fact": "Van Gogh 1883-1885 yıllarını Nuenen'de geçirdi; Patates Yiyenler'i burada yaptı. Bu dönemde sonbaharda kavaklı yolları ve ormanları da boyadı.",
		"light": 0.95, "sun": Color("ffd0a0"), "sun_height": 0.18, "sun_az": 1.8,
		"zenith": Color("4a7ac8"), "horizon": Color("f0d0a0"), "fog_density": 0.012,
		"ground_low": Color("8a4a1a"), "ground_high": Color("d88a2a"), "road": Color("a87a4a"),
		"flower": Color("ff8a2a"), "stem": Color("6a4a1a"), "veg": "grass", "veg_density": 0.7,
		"trees": [["autumn", 4.0], ["poplar", 1.0], ["pine", 0.6]], "tree_density": 1.0,
		"arch": "farm", "village_rate": 0.15, "water": 0, "amp": 0.9, "curve": 16.0, "road_style": 0,
		"mount": [Color("8a6aa0"), Color("b8a0c0"), 20.0], "swirl": 0.35, "cloud": 0.6,
		"fog": true, "leaves": true, "dust": true,
		"people": ["walker"], "animals": [], "birds": 0.8,
		"amb": {"birds": 0.8, "crickets": 0.0, "wind": 0.5},
		"palette": [Color("8a2a12"), Color("e8601e"), Color("ffb02a"), Color("5a3a1a"), Color("f0d0a0"), Color("4a7ac8")],
		"missions": [
			{"type": "collect", "title": "Düşen yapraklar", "intro": "Sisin içinde parlayan 10 altın yaprağı topla.",
				"goal": 10, "time": 200.0, "color": Color("ffb02a"), "item": "altın yaprak"},
			{"type": "frames", "title": "Kavaklı yol", "intro": "Kıvrımlı orman yolundaki 8 çerçeveden sırayla geç.",
				"goal": 8, "time": 160.0, "color": Color("ffd23a"), "item": "çerçeve"},
			{"type": "photo", "title": "Işık süzmesi", "intro": "Güneşin ağaçların arasından süzüldüğü 3 yeri bul ve fotoğraf çek.",
				"goal": 3, "time": 240.0, "color": Color("fff0c0"), "item": "manzara"},
		],
	})
	# 8 ------------------------------------------------------------ Akdeniz Köyü
	R.append({
		"key": "mediterranean", "village": "sea", "name": "Akdeniz Köyü", "year": "Saintes-Maries-de-la-Mer, Haziran 1888",
		"tod": "Öğle güneşi", "chapter": 4,
		"story": "Vincent birkaç günlüğüne denize gidiyor. Beyaz evler, kıyıdaki renkli balıkçı tekneleri ve rengi her an değişen bir deniz.",
		"letters": ["Sevgili Theo, ilk kez Akdeniz'i görüyorum. Rengi her an değişiyor.", "Kumsalda yeşil, kırmızı, mavi tekneler var. Çiçek gibi duruyorlar.", "Deniz bana renklerin ne kadar cesur olabileceğini gösterdi."],
		"fact": "Haziran 1888'de Saintes-Maries-de-la-Mer'e gitti. Kumsaldaki balıkçı teknelerini ve köyün beyaz evlerini boyadı; denizin rengini uskumruya benzetti.",
		"light": 0.98, "sun": Color("fff2d8"), "sun_height": 0.6, "sun_az": 0.2,
		"zenith": Color("0e58d0"), "horizon": Color("7cc8ee"), "fog_density": 0.002,
		"ground_low": Color("6a9a3a"), "ground_high": Color("d0a85a"), "road": Color("d0a870"),
		"flower": Color("ff5a3a"), "stem": Color("4a8a2a"), "veg": "poppy", "veg_density": 0.45,
		"trees": [["olive", 3.0], ["cypress", 1.0]], "tree_density": 0.45,
		"arch": "white", "village_rate": 0.55, "water": 2, "amp": 0.8, "curve": 10.0, "road_style": 0,
		"mount": [Color("6a9ad8"), Color("a8d0f0"), 30.0], "swirl": 0.3, "cloud": 0.35, "dust": true,
		"people": ["walker"], "animals": ["sheep"], "birds": 1.2,
		"amb": {"birds": 1.0, "crickets": 0.6, "wind": 0.4, "sea": 1.0},
		"palette": [Color("1060e0"), Color("20c0d0"), Color("ffffff"), Color("ff5a3a"), Color("ffd23a"), Color("4a8a2a")],
		"missions": [
			{"type": "collect", "title": "Deniz kabukları", "intro": "Kıyı yolunda parlayan 10 turkuaz kabuğu topla.",
				"goal": 10, "time": 200.0, "color": Color("30e0e8"), "item": "kabuk"},
			{"type": "deliver", "title": "Balıkçıların sepetleri", "intro": "Kumsaldan 4 sepeti alıp köyün beyaz evlerine götür.",
				"goal": 4, "time": 260.0, "color": Color("ffd23a"), "item": "sepet"},
			{"type": "photo", "title": "Teknelerin rengi", "intro": "Denizi ve köyü birlikte gören 3 noktayı bul ve fotoğraf çek.",
				"goal": 3, "time": 240.0, "color": Color("fff0c0"), "item": "manzara"},
		],
	})
	# 9 ------------------------------------------------------------ Dağ Geçidi
	R.append({
		"key": "mountain", "village": "alpilles", "name": "Dağ Geçidi", "year": "Alpilles, Saint-Rémy, 1889",
		"tod": "Gün doğumu", "chapter": 10,
		"story": "Hastanenin arkasındaki Alpilles dağları. Vincent kayaların kıvrımlarını gökyüzünün kıvrımlarıyla aynı fırçayla boyuyor.",
		"letters": ["Sevgili Theo, hastanenin arkasındaki dağlar sabah ışığında pembe.", "Kayaların kıvrımlarını gökyüzünün kıvrımlarıyla aynı fırçayla boyuyorum.", "Çoban sürüsüyle dağdan iniyor. Buralarda zaman yavaş akıyor."],
		"fact": "Saint-Rémy'deyken, hastanenin arkasındaki Alpilles tepelerini ve zeytinlikleri birçok kez boyadı. Saint-Rémy'de Dağlar tablosu 1889 yazına aittir.",
		"light": 1.05, "sun": Color("ffb080"), "sun_height": 0.1, "sun_az": -0.8,
		"zenith": Color("3050c0"), "horizon": Color("ffa070"), "fog_density": 0.006,
		"ground_low": Color("5a8a3a"), "ground_high": Color("c8a870"), "road": Color("b8a080"),
		"flower": Color("ffd23a"), "stem": Color("4a7a2a"), "veg": "grass", "veg_density": 0.55,
		"trees": [["pine", 3.0], ["olive", 1.0], ["cypress", 1.0]], "tree_density": 0.6,
		"arch": "stone", "village_rate": 0.12, "water": 0, "amp": 3.2, "curve": 26.0, "road_style": 0,
		"mount": [Color("5a5aa8"), Color("a08ac8"), 110.0], "swirl": 0.6, "cloud": 0.6, "fog": true,
		"people": [], "animals": ["sheep"], "birds": 0.8,
		"amb": {"birds": 0.7, "crickets": 0.0, "wind": 0.8},
		"palette": [Color("3050c0"), Color("ffa070"), Color("5a5aa8"), Color("c8a870"), Color("4a7a2a"), Color("ffe0b0")],
		"missions": [
			{"type": "frames", "title": "Keskin virajlar", "intro": "Dağ yolundaki 8 çerçeveden sırayla geç. Virajlarda yavaşla.",
				"goal": 8, "time": 180.0, "color": Color("ffd23a"), "item": "çerçeve"},
			{"type": "collect", "title": "Sabah ışığı", "intro": "Zirvelere vuran 10 ışığı topla.",
				"goal": 10, "time": 220.0, "color": Color("ffb080"), "item": "ışık"},
			{"type": "photo", "title": "Vadiye bakış", "intro": "Vadiyi en geniş gören 3 noktayı bul ve fotoğraf çek.",
				"goal": 3, "time": 260.0, "color": Color("fff0c0"), "item": "manzara"},
		],
	})
	# 10 ----------------------------------------------------------- Yağmurlu Gece Bulvarı
	R.append({
		"key": "boulevard", "village": "montmartre", "name": "Montmartre Değirmenleri", "year": "Paris, Montmartre, 1886",
		"tod": "Bulutlu gün, çisenti", "chapter": 2,
		"story": "Paris'te, kardeşi Theo'nun Montmartre'deki evinde yaşıyor. İzlenimcileri ve Japon baskılarını tanıyor; paleti gün geçtikçe aydınlanıyor.",
		"letters": ["Sevgili Theo, Paris'te seninle yaşamak bana çok şey öğretiyor.", "Montmartre'nin değirmenleri yağmurda bile güzel. Paletim gittikçe aydınlanıyor.", "Yeni ressam dostlar buldum. Renklerim artık daha parlak, daha cesur."],
		"fact": "Van Gogh 1886-1888 arasında Paris'te kardeşi Theo ile yaşadı. Burada izlenimcilerle tanıştı, Japon baskıları topladı ve renkleri parlaklaştı.",
		"light": 0.95, "sun": Color("fff0dc"), "sun_height": 0.45, "sun_az": 1.0,
		"zenith": Color("7f9ab8"), "horizon": Color("e2e4d8"), "fog_density": 0.006,
		"ground_low": Color("3f6a32"), "ground_high": Color("8c9c4c"), "road": Color("8a7a66"),
		"flower": Color("ff5a5a"), "stem": Color("2f5a2a"), "veg": "grass", "veg_density": 0.45,
		"trees": [["plane", 2.0]], "tree_density": 0.3,
		"arch": "town", "village_rate": 1.0, "water": 0, "amp": 0.25, "curve": 3.0, "road_style": 2,
		"mount": [Color("6a7a8a"), Color("9aa6b0"), 14.0], "swirl": 0.5, "cloud": 0.9,
		"rain": true, "wet": 0.6, "on_road": true,
		"people": ["walker", "umbrella"], "animals": ["horse"], "birds": 0.4,
		"amb": {"birds": 0.4, "crickets": 0.0, "wind": 0.5},
		"palette": [Color("7f9ab8"), Color("e8e2cc"), Color("c8402a"), Color("3f6a32"), Color("6a5a48"), Color("ffffff")],
		"missions": [
			{"type": "collect", "title": "Vitrin ışıkları", "intro": "Değirmenlere çıkan ıslak yokuşta parlayan 10 renkli ışığı topla.",
				"goal": 10, "time": 200.0, "color": Color("ff5a8a"), "item": "ışık", "on_road": true},
			{"type": "deliver", "title": "Theo'ya tablolar", "intro": "Atölyeden 4 tabloyu alıp Theo'nun galerisine götür.",
				"goal": 4, "time": 220.0, "color": Color("ffc82a"), "item": "tablo"},
			{"type": "frames", "title": "Montmartre turu", "intro": "Değirmenlerin arasındaki 8 çerçeveden sırayla geç.",
				"goal": 8, "time": 160.0, "color": Color("ffd23a"), "item": "çerçeve"},
		],
	})
	# 11 ----------------------------------------------------------- Lavanta ve İris Düşleri
	R.append({
		"key": "lavender", "village": "garden", "name": "Lavanta ve İris Düşleri", "year": "Saint-Rémy, Mayıs 1889",
		"tod": "Pastel gün batımı", "chapter": 8,
		"story": "Vincent, Saint-Rémy'deki hastanenin bahçesinde irisleri boyuyor. Çevredeki Provence tepeleri mora boyanmış.",
		"letters": ["Sevgili Theo, hastanenin bahçesinde irisler açtı.", "Morun ve mavinin arasında tek bir beyaz iris parlıyor.", "Bahçede çalışmak bana huzur veriyor. Her gün biraz daha iyiyim."],
		"fact": "İrisler'i Saint-Rémy'deki hastaneye yattığı ilk haftalarda, bahçede boyadı. Resim yapmanın onu iyileştirdiğini kardeşine yazdı.",
		"light": 1.0, "sun": Color("ffb8a0"), "sun_height": 0.12, "sun_az": 2.0,
		"zenith": Color("5a6ad8"), "horizon": Color("ffb8c8"), "fog_density": 0.004,
		"ground_low": Color("5a8a3a"), "ground_high": Color("c8b870"), "road": Color("d8b890"),
		"flower": Color("8a5ae8"), "stem": Color("4a7a3a"), "veg": "lavender", "veg_density": 1.0,
		"trees": [["olive", 2.0], ["cypress", 1.5]], "tree_density": 0.3,
		"arch": "farm", "village_rate": 0.22, "water": 0, "amp": 1.1, "curve": 12.0, "road_style": 0,
		"mount": [Color("8a6ac8"), Color("c8a8e0"), 35.0], "swirl": 0.45, "cloud": 0.55, "dust": true,
		"people": ["farmer"], "animals": ["sheep"], "birds": 1.0, "hidden": true,
		"amb": {"birds": 1.0, "crickets": 0.6, "wind": 0.3},
		"palette": [Color("4a2ee0"), Color("8a5ae8"), Color("ffb8c8"), Color("a8dc4a"), Color("ff7a1e"), Color("f8f4ff")],
		"missions": [
			{"type": "collect", "title": "Beyaz irisler", "intro": "9 beyaz iris morların arasına saklanmış. Süre az ama her bulduğun 8 saniye kazandırır.",
				"goal": 9, "time": 100.0, "time_bonus": 10.0, "color": Color("f8f4ff"), "item": "beyaz iris", "hidden": true},
			{"type": "frames", "title": "Mor sıralar", "intro": "Lavanta sıralarının arasındaki 8 çerçeveden geç.",
				"goal": 8, "time": 160.0, "color": Color("ffd23a"), "item": "çerçeve"},
			{"type": "photo", "title": "Pastel akşam", "intro": "Gün batımını en güzel gören 3 noktayı bul ve fotoğraf çek.",
				"goal": 3, "time": 240.0, "color": Color("ffb8c8"), "item": "manzara"},
		],
	})
	# 12 ----------------------------------------------------------- Karla Boyanmış Köy
	R.append({
		"key": "snow", "village": "snowfield", "name": "Karla Boyanmış Köy", "year": "Arles, Şubat 1888",
		"tod": "Hafif kar yağışı", "chapter": 3,
		"story": "Vincent güneşi bulmak için Arles'a geliyor ama kasaba karla karşılıyor onu. Beyazın içinde maviyi, morları ve sıcak pencereleri görüyor.",
		"letters": ["Sevgili Theo, Arles'a geldim ve her yer karla kaplı.", "Kar aslında beyaz değil; içinde mavi, pembe, sarı var.", "Kar eriyince meyve ağaçları çiçek açacak. Baharı sabırsızlıkla bekliyorum."],
		"fact": "Van Gogh 20 Şubat 1888'de Arles'a vardığında kasaba kar altındaydı. İlk resimlerinden biri Karlı Manzara oldu.",
		"light": 0.95, "sun": Color("ffe0c8"), "sun_height": 0.2, "sun_az": 1.4,
		"zenith": Color("3a6ad8"), "horizon": Color("d0e0ff"), "fog_density": 0.007,
		"ground_low": Color("d8e4ff"), "ground_high": Color("ffffff"), "road": Color("9a8aa8"),
		"flower": Color("ffffff"), "stem": Color("6a7a8a"), "veg": "none", "veg_density": 0.0,
		"trees": [["pine", 3.0], ["poplar", 1.0]], "tree_density": 0.55,
		"arch": "snow", "village_rate": 0.4, "water": 0, "amp": 0.9, "curve": 10.0, "road_style": 3,
		"mount": [Color("7a8ad8"), Color("b8c8f0"), 40.0], "swirl": 0.35, "cloud": 0.75, "snow": true,
		"people": ["walker"], "animals": [], "birds": 0.4,
		"amb": {"birds": 0.3, "crickets": 0.0, "wind": 0.6},
		"palette": [Color("3a6ad8"), Color("d0e0ff"), Color("ffffff"), Color("ffb84a"), Color("8a6aa0"), Color("2a3a5a")],
		"missions": [
			{"type": "collect", "title": "Sıcak pencereler", "intro": "Karlı köyde parlayan 10 sıcak ışığı topla.",
				"goal": 10, "time": 210.0, "color": Color("ffb84a"), "item": "sıcak ışık"},
			{"type": "deliver", "title": "Odun taşı", "intro": "Ormandan 4 demet odunu köydeki evlere götür.",
				"goal": 4, "time": 230.0, "color": Color("c8884a"), "item": "odun"},
			{"type": "photo", "title": "Karlı manzara", "intro": "Karlı ovayı en güzel gören 3 noktayı bul ve fotoğraf çek.",
				"goal": 3, "time": 240.0, "color": Color("ffffff"), "item": "manzara"},
		],
	})
	return R
