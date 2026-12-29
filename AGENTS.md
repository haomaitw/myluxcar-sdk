# AI 開工指引（SDK）

**現況：標準為 1.0 草案。** 車機測試版 1.0.7 起可於車上試用；先於電腦預覽，再依 `docs/車上試用.md` 進行。安裝至車機前，須由使用者確認車輛停妥於 P 檔，並由使用者親自執行。

## 指令

| 用途 | 指令 |
|---|---|
| 編譯 SDK、工具與範例，並執行全部測試 | `./build.sh` |
| 建立專案（最後一項為 `center` 或 `cluster`） | `./mlc new <資料夾> <套件> <名稱> center` |
| 編譯、檢查並產生預覽 | `./build-app.sh <資料夾>` |
| 只檢查 | `./mlc check <資料夾>` |

需要 JDK 17 以上與 Android SDK。找不到路徑時設定 `JAVA_HOME`、`ANDROID_HOME`。

## 專案結構

| 檔案 | 說明 |
|---|---|
| `assets/myluxcar.json` | 清單檔；車輛資料須逐項宣告用途 |
| `src/…/MainContent.java` | 顯示內容，不使用 Android 類別 |
| `src/…/Widgets.java` | 接收更新要求；2 秒內回覆，不等待網路 |
| `PreviewMain.java` | 產生 `normal`、`nodata`、`long` 三種預覽資料 |

## 必守規則

- 只描述內容，不可自訂顏色、字型、字級、圖片、動畫或版面。
- 時間使用 epoch 秒；倒數與計時使用 `countdownTo`、`elapsedSince`，不可提高更新頻率。
- 沒有資料時傳入 `null`，由系統顯示「--」，不可填入預設值。
- 以 `r.size` 判斷尺寸可放的內容；儀表與 `1x1` 不可使用圖示。
- 不在背景常駐；使用網路時，須於清單檔列出所有主機。
- 可用的車輛資料僅限 `CarField` 所列，全部唯讀；不可加入車輛控制。

## 完成條件

1. `./build-app.sh` 顯示錯誤 0。
2. 已檢視每個尺寸與狀態的預覽圖，文字未截斷。
3. 修改 SDK 本身時，`./build.sh` 完整通過，且規格文件、檢查工具與測試同步更新。

詳細內容見 `docs/規格.md`、`docs/API參考.md`、`docs/設計準則.md`。
