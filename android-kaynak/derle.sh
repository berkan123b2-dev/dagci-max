#!/bin/bash
# Climber Max / Dağcı Max — APK + AAB derleyici (Gradle'sız)
# Kullanım:  ./derle.sh <versionCode> <versionName>
#   örnek:   ./derle.sh 33 3.8
#
# Gerekenler (temiz bir Ubuntu kutusunda tek seferlik):
#   apt-get install -y aapt zipalign apksigner dalvik-exchange android-sdk-platform-23
#   pip download aapt2 -d /tmp/a2 && unzip -o /tmp/a2/aapt2-*.whl -d /tmp/a2/x \
#     && install -m755 /tmp/a2/x/aapt2/bin/Linux/aapt2 /usr/local/bin/aapt2
#   curl -sL -o /tmp/bundletool.jar \
#     https://github.com/google/bundletool/releases/download/1.17.2/bundletool-all-1.17.2.jar
#
# Not: Google'ın Maven deposu (dl.google.com) bu ortamda kapalı; aapt2 bu yüzden
# pypi paketinden alınıyor, android.jar ise Ubuntu'nun platform-23 paketinden.
set -euo pipefail

VC="${1:?versionCode gerekli}"
VN="${2:?versionName gerekli}"
HERE="$(cd "$(dirname "$0")" && pwd)"
OYUN="${OYUN:-$HERE/../tirmanis.html}"
ANAHTAR="${ANAHTAR:-$HERE/../dagcimax-imza-anahtari.jks}"
PAROLA="${PAROLA:-dagcimax123}"
TAKMA="${TAKMA:-dagcimax}"
AJ="${AJ:-/usr/lib/android-sdk/platforms/android-23/android.jar}"
BT="${BT:-/tmp/bundletool.jar}"
B="$(mktemp -d)"

echo "▸ çalışma dizini: $B"
mkdir -p "$B"/{src/com/dagcimax/app,assets,gen,classes,out,aab}
cp -r "$HERE/res" "$B/res"
cp "$HERE"/src/com/dagcimax/app/*.java "$B/src/com/dagcimax/app/"
cp "$OYUN" "$B/assets/index.html"
sed -e "s/android:versionCode=\"[0-9]*\"/android:versionCode=\"$VC\"/" \
    -e "s/android:versionName=\"[^\"]*\"/android:versionName=\"$VN\"/" \
    "$HERE/AndroidManifest.xml" > "$B/AndroidManifest.xml"
cd "$B"

echo "▸ kaynaklar (aapt)"
aapt package -f -m -J gen -M AndroidManifest.xml -S res -A assets -I "$AJ" -F out/base.ap_

echo "▸ java"
javac -nowarn -source 8 -target 8 -bootclasspath "$AJ" -d classes $(find src gen -name '*.java')

echo "▸ dex"
dalvik-exchange --dex --min-sdk-version=21 --output=out/classes.dex classes >/dev/null

echo "▸ apk"
cd out
cp base.ap_ ham.apk
aapt add -f ham.apk classes.dex >/dev/null
zipalign -f -p 4 ham.apk hizali.apk
apksigner sign --ks "$ANAHTAR" --ks-key-alias "$TAKMA" \
  --ks-pass "pass:$PAROLA" --key-pass "pass:$PAROLA" \
  --v1-signing-enabled true --v2-signing-enabled true \
  --out ClimberMax.apk hizali.apk
apksigner verify --print-certs ClimberMax.apk | grep "SHA-256 digest" | head -1
cd ..

echo "▸ aab"
aapt2 compile --dir res -o aab/res.zip
aapt2 link --proto-format -o aab/base-proto.apk -I "$AJ" \
  --manifest AndroidManifest.xml -A assets \
  --min-sdk-version 21 --target-sdk-version 36 aab/res.zip
cd aab
unzip -o -q base-proto.apk -d x
mkdir -p base/manifest base/dex
cp x/AndroidManifest.xml base/manifest/AndroidManifest.xml
cp ../out/classes.dex       base/dex/classes.dex
cp x/resources.pb           base/resources.pb
[ -d x/res ]    && cp -r x/res    base/res
[ -d x/assets ] && cp -r x/assets base/assets
(cd base && zip -q -r -X ../base.zip .)
java -jar "$BT" build-bundle --modules=base.zip --output=ClimberMax.aab --overwrite
jarsigner -keystore "$ANAHTAR" -storepass "$PAROLA" -keypass "$PAROLA" \
  -sigalg SHA256withRSA -digestalg SHA-256 -sigfile DAGCIMAX \
  ClimberMax.aab "$TAKMA" >/dev/null
cd ..

echo "▸ doğrulama"
aapt dump badging out/ClimberMax.apk | head -2
java -jar "$BT" build-apks --bundle=aab/ClimberMax.aab --output=aab/test.apks \
  --mode=universal --ks="$ANAHTAR" --ks-key-alias="$TAKMA" \
  --ks-pass="pass:$PAROLA" --key-pass="pass:$PAROLA" --overwrite >/dev/null
unzip -o -q aab/test.apks -d aab/u
echo -n "  AAB'den üretilen APK: "; aapt dump badging aab/u/universal.apk | head -1
echo -n "  içindeki oyun aynı mı: "
unzip -o -q aab/u/universal.apk -d aab/v
cmp -s aab/v/assets/index.html "$OYUN" && echo "EVET" || echo "HAYIR — DUR!"

cp out/ClimberMax.apk "$HERE/../ClimberMax.apk"
cp aab/ClimberMax.aab "$HERE/../ClimberMax.aab"
echo "✓ bitti → ClimberMax.apk · ClimberMax.aab  (vc $VC · $VN)"
