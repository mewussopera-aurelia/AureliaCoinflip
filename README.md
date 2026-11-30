# AureliaCoinflip

Aurelia için bahissiz yazı-tura mini oyunu. Vault veya ekonomi bağlantısı içermez; para yatırmaz, çekmez ya da ödül vermez.

## Özellikler
- `/cf` ve `/cf oyna`: Mor-beyaz menüyü açar.
- Menüden YAZI veya TURA seçerek rastgele sonuç alırsın.
- `/cf yardim`: Komut yardımı.
- `folia-supported: true`; zamanlayıcı kullanmadığı için oyuncu etkileşimleri kendi Folia bölge iş parçacığında işlenir.

## Derleme
- JDK 21 veya üstü
- Gradle 8.10 veya üstü

Proje klasöründe:

```bash
gradle build
```

Oluşan dosya: `build/libs/AureliaCoinflip-1.0.0.jar`

## Kurulum
1. Sunucuyu durdur.
2. JAR dosyasını `plugins` klasörüne yükle.
3. Sunucuyu başlat.
4. Oyunda `/cf` yaz.

## Sürüm notu
Bu kaynak proje Paper API 1.21.4 ile derlenecek şekilde ayarlanmıştır ve Java 21 bytecode hedefler. Folia 26.1.2 dahil 1.21.4–26.1.2 aralığında çalıştığı, her hedef sunucu sürümünde gerçek test yapılmadan garanti edilemez. Sunucuda Java 25 bulunduğu ekran görüntüsünden anlaşılmaktadır; Java 25, Java 21 hedefli bytecode'u çalıştırabilir.
