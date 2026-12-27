#!/bin/bash
# 反向測試：每一個故意做錯的專案都必須被檢查工具擋下。
cd "$(dirname "$0")/../.."
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
n=0; bad=0
try() { # 名稱 檔案 原文 改成
    rm -rf "$T/p"; cp -R examples/widget-trip "$T/p"
    python3 - "$T/p/$2" "$3" "$4" <<'P' || exit 1
import sys
f,a,b=sys.argv[1:]; s=open(f,encoding='utf-8').read(); assert a in s, a
open(f,'w',encoding='utf-8').write(s.replace(a,b,1))
P
    n=$((n+1)); ./mlc check "$T/p" > "$T/log" 2>&1 && { echo "沒有擋下：$1"; bad=$((bad+1)); }
    grep -q '^錯誤' "$T/log" || { echo "不是因為規則而失敗：$1"; cat "$T/log"; bad=$((bad+1)); }
}
M=AndroidManifest.xml; J=assets/myluxcar.json
try "Service 沒有權限保護" $M 'android:permission="app.myluxcar.permission.BIND_WIDGET"' ''
try "喚醒鎖" $M '<queries>' '<uses-permission android:name="android.permission.WAKE_LOCK" /><queries>'
try "開機啟動" $M '<queries>' '<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" /><queries>'
try "直接讀取車輛屬性" $M '<queries>' '<uses-permission android:name="android.car.permission.CAR_SPEED" /><queries>'
try "連網未申報" $M '<queries>' '<uses-permission android:name="android.permission.INTERNET" /><queries>'
try "套件名稱不符" $J 'app.myluxcar.sample.trip' 'com.example.other'
try "Service 名稱不符" $J '".Widgets"' '".Other"'
try "申請車門狀態" $J '"range"' '"doors"'
try "缺少尺寸預覽" $J '"c1x2", ' '"c1x2", "2x2", '
try "儀表只支援 c1x2" $J '"c1x2", "c1x3", "c2x3"' '"c1x2"'
try "文字過長" preview/goal.c1x3.normal.json '行程目標' '本次行程的目標完成進度'
try "儀表使用警示字" preview/goal.c1x3.normal.json '行程目標' '煞車警告'
rm -rf "$T/p"; cp -R examples/widget-trip "$T/p"; rm "$T/p/preview/goal.c1x3.nodata.json"
n=$((n+1)); ./mlc check "$T/p" >/dev/null 2>&1 && { echo "沒有擋下：缺少 nodata"; bad=$((bad+1)); }
echo "反向測試 $n 項，失敗 $bad 項"; [ $bad = 0 ]
