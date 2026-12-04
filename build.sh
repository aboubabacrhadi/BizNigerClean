#!/data/data/com.termux/files/usr/bin/bash
set -e

ANDROID_JAR=""
for candidate in \
    "$HOME/Android/Sdk/platforms/android-35/android.jar" \
    "$HOME/Android/Sdk/platforms/android-34/android.jar" \
    "$HOME/android-sdk/platforms/android-34/android.jar" \
    "$HOME/android-sdk/platforms/android-33/android.jar" \
    "$PREFIX/share/aapt/android.jar"
do
    if [ -f "$candidate" ]; then
        ANDROID_JAR="$candidate"
        break
    fi
done

if [ -z "$ANDROID_JAR" ]; then
    echo "Erreur : android.jar introuvable."
    exit 1
fi

rm -rf build/gen build/obj build/apk
mkdir -p build/gen build/obj build/apk

aapt2 compile --dir res -o build/obj/res.zip
aapt2 link -o build/apk/BizNiger-unsigned.apk \
    -I "$ANDROID_JAR" \
    --manifest AndroidManifest.xml \
    --java build/gen \
    -A assets \
    build/obj/res.zip

find src build/gen -name "*.java" > build/sources.txt
javac -source 17 -target 17 -cp "$ANDROID_JAR" -d build/obj @build/sources.txt

d8 --lib "$ANDROID_JAR" --output build/apk $(find build/obj -name "*.class")

cd build/apk
zip -q BizNiger-unsigned.apk classes.dex
cd ~/BizNigerClean

if [ ! -f keystore.jks ]; then
    keytool -genkeypair -v -keystore keystore.jks -alias bizniger \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -storepass 123456 -keypass 123456 \
        -dname "CN=BizNiger, OU=Mobile, O=BizNiger, L=Niamey, S=Niamey, C=NE"
fi

apksigner sign --ks keystore.jks \
    --ks-pass pass:123456 \
    --key-pass pass:123456 \
    --out build/apk/BizNiger-signed.apk \
    build/apk/BizNiger-unsigned.apk

cp build/apk/BizNiger-signed.apk /sdcard/Download/BizNiger.apk 2>/dev/null || true
echo "TERMINE : /sdcard/Download/BizNiger.apk"
