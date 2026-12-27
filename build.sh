#!/bin/bash
# 編譯 SDK、檢查工具與三個範例，產生預覽並執行檢查。只在本機執行，不連線、不安裝到任何裝置。
# 需要：JDK 17 以上、Android SDK（platform 33 以上、build-tools 34 以上）。
set -euo pipefail
cd "$(dirname "$0")"
[ -n "${JAVA_HOME:-}" ] || for j in /opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home /usr/lib/jvm/java-17-openjdk-amd64; do [ -x "$j/bin/javac" ] && export JAVA_HOME="$j" && break; done
[ -n "${ANDROID_HOME:-}" ] || for s in "$HOME/Library/Android/sdk" "$HOME/Android/Sdk" /opt/homebrew/share/android-commandlinetools; do [ -d "$s/build-tools" ] && export ANDROID_HOME="$s" && break; done
: "${JAVA_HOME:?請設定 JAVA_HOME（JDK 17 以上）}" "${ANDROID_HOME:?請設定 ANDROID_HOME}"
BT=$(ls -d "$ANDROID_HOME"/build-tools/*/ | sort -V | tail -1); BT=${BT%/}
AJ=$(ls "$ANDROID_HOME"/platforms/android-*/android.jar | sort -V | tail -1)
export PATH="$JAVA_HOME/bin:$PATH"
JC="javac -encoding UTF-8 -Xlint:all,-options,-serial"
O=out; rm -rf $O; mkdir -p $O/core $O/render $O/android $O/tools

echo "== SDK 與工具"
$JC --release 11 -d $O/core $(find sdk/core/src -name '*.java')
$JC --release 11 -cp $O/core -d $O/render $(find sdk/render/src -name '*.java')
$JC --release 11 -cp $O/core:$O/render -d $O/tools $(find tools/src -name '*.java')
$JC -source 11 -target 11 -cp "$O/core:$AJ" -d $O/android $(find sdk/android/src -name '*.java')
jar cf $O/myluxcar-sdk.jar -C $O/core . -C $O/android .
printf 'Main-Class: app.myluxcar.tools.Mlc\n' > $O/m.txt
jar cfm $O/mlc.jar $O/m.txt -C $O/core . -C $O/render . -C $O/tools . -C tools template

echo "== 自動測試"
mkdir -p $O/test
$JC --release 11 -cp $O/mlc.jar -d $O/test tools/test/*.java examples/app-parking/src/app/myluxcar/sample/parking/ParkingFee.java
java -cp $O/mlc.jar:$O/test SpecTest

for e in app-parking widget-departure widget-trip; do ./build-app.sh examples/$e; done
./mlc scene $O/preview/scene examples/widget-departure examples/widget-trip
echo "== 反向測試"; tools/test/negative.sh
echo "== 開發流程"; tools/test/flow.sh
echo "完成：安裝檔在 out/，預覽在 out/preview/"
