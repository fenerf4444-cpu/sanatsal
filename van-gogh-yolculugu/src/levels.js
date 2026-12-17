// Altı tablo, altı dünya. Her bölümün ışığı, gökyüzü, toprağı, çiçeği, sesi ve görevi burada.
// Renkler sayı (0xRRGGBB), palette ise menüdeki boyalı küçük resimler için.

export const LEVELS = [
  {
    key: 'sunflowers', village: 'arles',
    name: 'Ayçiçekleri', year: 'Arles, 1888',
    intro: 'Arles\'ta güneş batıyor. Vincent\'in sarı evinin önünden geçip tarladaki 12 parlak boya damlasını topla.',
    goal: 12, time: 180, color: 0xffc21a, item: 'boya damlası',
    fact: 'Van Gogh, Arles\'taki Sarı Ev\'i arkadaşı Gauguin\'in odasını süslemek için ayçiçeği tablolarıyla donattı. Bu seriden beş farklı resim yaptı.',
    light: 1.0, sun: 0xffc98a, sunHeight: 0.3, zenith: 0x3b6fb5, fog: 0xf0c890, fogDensity: 0.006,
    groundLow: 0x5c7d2c, groundHigh: 0xb8a548, flowerTint: 0xffc21a,
    amb: { birds: 1, crickets: 0.1, wind: 0.3 },
    palette: ['#2f5fa8', '#f5c518', '#e8a317', '#7a9a2e', '#fbe38a', '#d97b1c']
  },
  {
    key: 'wheat', village: 'auvers',
    name: 'Kargalı Buğday Tarlası', year: 'Auvers, 1890',
    intro: 'Fırtınalı bir gök, altın başaklar. Kargalara çarpmadan 10 mavi fırça izini bul. Her çarpışma 10 saniye götürür.',
    goal: 10, time: 200, color: 0x5b8bff, item: 'fırça izi',
    fact: 'Uzun süre Van Gogh\'un son tablosu sanıldı. Kendisi bu tarlaları "hüzün ve aşırı yalnızlık" ama aynı zamanda "kırın sağlığı ve gücü" olarak anlatmıştı.',
    light: 0.7, sun: 0xffe2b0, sunHeight: 0.22, zenith: 0x1b2d6b, fog: 0x6f80a8, fogDensity: 0.009,
    groundLow: 0x86762a, groundHigh: 0xd9b24c, flowerTint: 0xe9c25a, wheat: true,
    rain: 1, crows: 40,
    amb: { birds: 0, crickets: 0, wind: 0.9, crows: true },
    palette: ['#1b2d6b', '#2e4a9e', '#e1b64a', '#c28a2a', '#20221f', '#5d7a3a']
  },
  {
    key: 'starry', village: 'stremy',
    name: 'Yıldızlı Gece', year: 'Saint Rémy, 1889',
    intro: 'Gökyüzü dönüyor, selviler alev gibi. Köyün ışıkları arasında 8 yıldız tozunu topla.',
    goal: 8, time: 220, color: 0xfff08a, item: 'yıldız tozu',
    fact: 'Van Gogh bu manzarayı Saint Rémy\'deki odasının penceresinden, sabaha karşı gördüğü gökten yola çıkarak gündüz, hafızasından boyadı.',
    light: 0.45, sun: 0xb8c8ff, sunHeight: 0.5, zenith: 0x0a1846, fog: 0x1c3172, fogDensity: 0.007,
    groundLow: 0x15304a, groundHigh: 0x2e5560, flowerTint: 0x4a7ad8,
    starry: 1, night: true,
    amb: { birds: 0, crickets: 1, wind: 0.4, night: true },
    palette: ['#0a1846', '#2747a8', '#5d8be0', '#f6d65a', '#fff3b0', '#1d3a2a']
  },
  {
    key: 'almond', village: 'almond',
    name: 'Badem Çiçekleri', year: 'Saint Rémy, 1890',
    intro: 'Bahar geldi, badem ağaçları çiçek açtı. Rüzgârda süzülen 14 pembe yaprağı yakala. Yapraklar yerinde durmuyor.',
    goal: 14, time: 210, color: 0xff7fae, item: 'çiçek yaprağı',
    fact: 'Van Gogh bu tabloyu yeni doğan yeğeni Vincent için yaptı. Mavi gök önündeki çiçek açmış dallar yeni bir hayatı simgeliyordu.',
    light: 1.1, sun: 0xfff2dc, sunHeight: 0.6, zenith: 0x4f9fd6, fog: 0xc4e2ee, fogDensity: 0.005,
    groundLow: 0x6c9858, groundHigh: 0xa9c88c, flowerTint: 0xfff0f4,
    blossom: 1, moving: true, petals: true,
    amb: { birds: 1.5, crickets: 0, wind: 0.5 },
    palette: ['#4f9fd6', '#8cc6e8', '#fdf2f5', '#f4b6c8', '#3a4a3a', '#d8ecf5']
  },
  {
    key: 'cafe', village: 'cafe',
    name: 'Kafe Terası', year: 'Arles, 1888',
    intro: 'Gece kafenin sarı ışığı sokağı ısıtıyor. Yoldan ayrılmadan fenerlerin altındaki 10 altın ışığı topla.',
    goal: 10, time: 200, color: 0xffcf4a, item: 'altın ışık',
    fact: 'Van Gogh\'un siyah kullanmadan boyadığı ilk yıldızlı gece manzarasıdır. Gece mavisi, mor ve yeşille boyamayı burada denedi.',
    light: 0.4, sun: 0xa8b8ff, sunHeight: 0.45, zenith: 0x12245c, fog: 0x2a3a76, fogDensity: 0.008,
    groundLow: 0x3a3a52, groundHigh: 0x56506a, flowerTint: 0xf2b84a,
    starry: 0.7, night: true, lamps: true, onRoad: true, cafe: true,
    amb: { birds: 0, crickets: 0.5, wind: 0.2, night: true },
    palette: ['#12245c', '#f2b52c', '#f7d76a', '#2c6d4f', '#8a5a2b', '#ffffff']
  },
  {
    key: 'irises', village: 'garden',
    name: 'İrisler', year: 'Saint Rémy, 1889',
    intro: 'Bahçe mor irislerle dolu. 9 beyaz iris çiçeklerin arasına saklanmış. Süren az ama her bulduğun 8 saniye kazandırır.',
    goal: 9, time: 60, timeBonus: 8, color: 0xf4f0ff, item: 'beyaz iris',
    fact: 'Van Gogh İrisler\'i hastaneye yattığı ilk haftada bahçede boyadı. Resmin "deliliğe karşı paratoner" olduğunu yazmıştı.',
    light: 1.0, sun: 0xfff0d8, sunHeight: 0.5, zenith: 0x6aa6d0, fog: 0xd6e6c8, fogDensity: 0.006,
    groundLow: 0x4c7838, groundHigh: 0x90ae5a, flowerTint: 0x4b3fb8,
    hidden: true,
    amb: { birds: 1, crickets: 0.2, wind: 0.3 },
    palette: ['#4b3fb8', '#6d5fd6', '#3f7a3a', '#a4c46a', '#e7702c', '#f4f0ff']
  }
];
