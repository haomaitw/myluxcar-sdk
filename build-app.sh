#!/bin/bash
# 編譯一個專案並檢查：./build-app.sh <專案資料夾>。先執行一次 ./build.sh 產生工具。
# 預設使用本機測試簽章，只能自己測試。正式版本：MLC_KEYSTORE=<自己的金鑰檔> ./build-app.sh <專案>，密碼由 apksigner 詢問，不會儲存。
set -euo pipefail
cd "$(dirname "$0")"
d=${1:?用法：./build-app.sh <專案資料夾>}; d=${d%/}; e=$(basename "$d"); O=out; w=$O/$e
[ -f $O/mlc.jar ] || { echo "請先執行 ./build.sh" >&2; exit 2; }
[ -f "$d/AndroidManifest.xml" ] || { echo "$d 沒有 AndroidManifest.xml；使用 Android Studio 的專案請以 Android Studio 編譯" >&2; exit 2; }
[ -n "${JAVA_HOME:-}" ] || for j in /opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home /usr/lib/jvm/java-17-openjdk-amd64; do [ -x "$j/bin/javac" ] && export JAVA_HOME="$j" && break; done
[ -n "${ANDROID_HOME:-}" ] || for s in "$HOME/Library/Android/sdk" "$HOME/Android/Sdk" /opt/homebrew/share/android-commandlinetools; do [ -d "$s/build-tools" ] && export ANDROID_HOME="$s" && break; done
: "${JAVA_HOME:?請設定 JAVA_HOME（JDK 17 以上）}" "${ANDROID_HOME:?請設定 ANDROID_HOME}"
BT=$(ls -d "$ANDROID_HOME"/build-tools/*/ | sort -V | tail -1); BT=${BT%/}
AJ=$(ls "$ANDROID_HOME"/platforms/android-*/android.jar | sort -V | tail -1)
export PATH="$JAVA_HOME/bin:$PATH"
JC="javac -encoding UTF-8 -Xlint:all,-options,-serial"
echo "== $e"
rm -rf "$w"; mkdir -p "$w/classes" "$w/dex"
if [ -f "$d/PreviewMain.java" ]; then
    mkdir -p "$w/preview" "$d/preview"
    $JC --release 11 -cp $O/core -d "$w/preview" "$d/PreviewMain.java" $(find "$d/src" -name '*Content.java')
    rm -f "$d"/preview/*.json; java -cp "$O/core:$w/preview" PreviewMain "$d/preview"
fi
./mlc check "$d"
"$BT/aapt2" compile --dir "$d/res" -o "$w/res.zip"
"$BT/aapt2" link -o "$w/base.apk" --manifest "$d/AndroidManifest.xml" -I "$AJ" -A "$d/assets" --min-sdk-version 33 --target-sdk-version 33 "$w/res.zip"
$JC -source 11 -target 11 -cp "$O/myluxcar-sdk.jar:$AJ" -d "$w/classes" $(find "$d/src" -name '*.java')
java -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 33 --lib "$AJ" --output "$w/dex" $(find "$w/classes" -name '*.class') $O/myluxcar-sdk.jar
(cd "$w/dex" && zip -q ../base.apk classes.dex)
"$BT/zipalign" -f 4 "$w/base.apk" "$w/aligned.apk"
if [ -n "${MLC_KEYSTORE:-}" ]; then
    "$BT/apksigner" sign --ks "$MLC_KEYSTORE" --out "$O/$e.apk" "$w/aligned.apk"
else
    K=$O/debug.keystore                                                         # 只在本機產生，不可用於送審
    [ -f $K ] || keytool -genkeypair -keystore $K -storepass android -keypass android -alias debug -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Local Debug" >/dev/null 2>&1
    "$BT/apksigner" sign --ks $K --ks-pass pass:android --out "$O/$e.apk" "$w/aligned.apk"
fi
./mlc apk "$d" "$O/$e.apk"
[ ! -d "$d/preview" ] || ./mlc render "$d" "$O/preview/$e"
echo "安裝檔：$O/$e.apk"
