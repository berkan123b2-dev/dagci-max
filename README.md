# Climber Max — Dağcı Max

Tek parmakla oynanan dikey tırmanış oyunu. Lisa'nın tamamlayamadığı on zirve listesini Max tırmanıyor.

**Gizlilik politikası:** https://berkan123b2-dev.github.io/dagci-max/

---

## Depoda ne var

| Klasör | İçerik |
|---|---|
| `oyun-kaynak/tirmanis.html` | Oyunun tamamı — tek dosya HTML/CSS/JS, dış bağımlılık yok. Tarayıcıda açınca çalışır. |
| `android-kaynak/` | Android paketinin kaynağı: manifest, kaynaklar, iki Java dosyası ve Gradle'sız derleme betiği. |
| `docs/` | GitHub Pages ile yayınlanan gizlilik politikası. |

## Oyun

- Paket adı: `com.dagcimax.app`
- Sürüm: 3.7 (versionCode 32)
- En düşük Android: 5.0 (API 21) · Hedef: API 36
- İnternet izni **yok**. Reklam yok, satın alma yok, hesap yok, veri toplama yok.
- Tüm ilerleme cihazın kendi deposunda (`localStorage`) durur.
- Diller: İngilizce ve Türkçe. Varsayılan, cihazın diline göre seçilir.

Android uygulaması, oyunun HTML dosyasını bir WebView içinde açan ince bir kabuktur — `assets/index.html`.

## Derleme

Gradle kullanılmıyor. Temiz bir Ubuntu makinesinde tek seferlik kurulum:

```bash
apt-get install -y aapt zipalign apksigner dalvik-exchange android-sdk-platform-23
pip download aapt2 -d /tmp/a2 && unzip -o /tmp/a2/aapt2-*.whl -d /tmp/a2/x \
  && install -m755 /tmp/a2/x/aapt2/bin/Linux/aapt2 /usr/local/bin/aapt2
curl -sL -o /tmp/bundletool.jar \
  https://github.com/google/bundletool/releases/download/1.17.2/bundletool-all-1.17.2.jar
```

Sonra:

```bash
cd android-kaynak && bash derle.sh <versionCode> <versionName>
# örnek: bash derle.sh 33 3.8
```

Betik hem imzalı APK hem imzalı AAB üretir ve kendini doğrular: AAB'den bir APK çıkarıp
içindeki oyunun kaynak dosyayla bayt bayt aynı olduğunu karşılaştırır.

> **Not:** `aapt2` Google'ın Maven deposunda durur ama bazı ağlarda `dl.google.com` kapalıdır;
> yukarıdaki PyPI paketi aynı binary'yi taşır. `android.jar` için platform-23 yeterlidir —
> manifest'teki `targetSdkVersion` yalnızca bir sayıdır, derlemek için o sürümün jar'ı gerekmez.

## İmza anahtarı

Anahtar **bu depoda değildir ve asla olmayacaktır** (`.gitignore` engeller).
Ayrı ve yedekli saklanır. Kaybolursa uygulama bir daha güncellenemez.

Derleme betiği anahtarı şu değişkenlerden okur: `ANAHTAR`, `PAROLA`, `TAKMA`.
