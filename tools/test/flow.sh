#!/bin/bash
# 開發流程測試：建立專案 → 編譯 → 檢查 → 比較更新 → 產生送審檔。使用臨時金鑰，結束即刪除。
set -uo pipefail
cd "$(dirname "$0")/../.."; R=$PWD
export ANDROID_HOME="${ANDROID_HOME:?}"; BT=$(ls -d "$ANDROID_HOME"/build-tools/*/ | sort -V | tail -1); BT=${BT%/}
T=$(mktemp -d); trap 'rm -rf "$T" out/flowcenter* out/flowcluster* out/preview/flowc*' EXIT
n=0; bad=0
yes() { n=$((n+1)); local t=$1; shift; "$@" > "$T/log" 2>&1 || { echo "失敗：$t"; cat "$T/log"; bad=$((bad+1)); }; }
no() { n=$((n+1)); local t=$1; shift; "$@" > "$T/log" 2>&1 && { echo "沒有擋下：$t"; bad=$((bad+1)); }; }
has() { n=$((n+1)); grep -q -- "$2" "$T/log" || { echo "沒有訊息「$2」：$1"; cat "$T/log"; bad=$((bad+1)); }; }
no "保留的套件前綴" ./mlc new "$T/x" app.myluxcar.mine 測試 center
no "名稱過長" ./mlc new "$T/x" com.example.mine 這是一個非常非常長的名稱
no "名稱含引號" ./mlc new "$T/x" com.example.mine 'a"b'
no "位置錯誤" ./mlc new "$T/x" com.example.mine 測試 door
n=$((n+1)); [ ! -e "$T/x" ] || { echo "失敗時留下檔案"; bad=$((bad+1)); }
for s in center cluster; do yes "建立 $s" ./mlc new "$T/flow$s" com.example.flow$s 我的小工具 $s; yes "編譯 $s" ./build-app.sh "$T/flow$s"; done
no "不覆蓋既有資料夾" ./mlc new "$T/flowcenter" com.example.flowcenter 測試
P=$T/flowcenter; cp "$P/assets/myluxcar.json" "$T/old.json"
yes "沒有改變" ./mlc diff "$T/old.json" "$P"; has "不用重新同意" "不需要重新同意"
python3 - "$P/assets/myluxcar.json" <<'Y'
import sys
f=sys.argv[1]; s=open(f,encoding='utf-8').read(); s=s.replace('"network": []','"network": ["api.example.com"]').replace('"1x1", ',''); open(f,'w',encoding='utf-8').write(s)
Y
yes "增加網站" ./mlc diff "$T/old.json" "$P"; has "要重新同意" "必須重新同意"; has "列出網站" "api.example.com"; has "減少尺寸" "減少了尺寸"
cp "$T/old.json" "$P/assets/myluxcar.json"; cd "$T"
no "缺更新說明" "$R/mlc" submit "$P" "$R/out/flowcenter.apk"; printf '第一版\n' > "$P/release-notes.txt"
no "測試簽章" "$R/mlc" submit "$P" "$R/out/flowcenter.apk"; has "說明原因" "測試簽章"
n=$((n+1)); [ -z "$(find . -name '*送審.zip')" ] || { echo "失敗時仍產生送審檔"; bad=$((bad+1)); }
keytool -genkeypair -keystore k.jks -storepass temp1234 -keypass temp1234 -alias a -keyalg RSA -keysize 2048 -dname "CN=Flow Test" >/dev/null 2>&1
"$BT/apksigner" sign --ks k.jks --ks-pass pass:temp1234 --out r.apk "$R/out/flowcenter/aligned.apk"
cp k.jks "$P/my.jks"; echo x > "$P/local.properties"
yes "產生送審檔" "$R/mlc" submit "$P" r.apk; has "未送出" "尚未送出"
unzip -l com.example.flowcenter-1-送審.zip > log 2>&1; has "含 APK" app.apk; has "含原始碼" source/src/com/example/flowcenter/MainContent.java; has "含預覽" preview/index.html
n=$((n+1)); grep -qE 'jks|local.properties' log && { echo "送審檔含有金鑰"; bad=$((bad+1)); }
echo "開發流程 $n 項，失敗 $bad 項"; [ $bad = 0 ]
