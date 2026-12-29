<p align="center"><img src="images/banner.png" alt="MyLuxCar 開發標準與 SDK" width="100%"></p>

<p align="center">
<a href="docs/第一個小工具.md"><b>10 分鐘教學</b></a>　・　
<a href="docs/車上試用.md"><b>車上試用</b></a>　・　
<a href="docs/API參考.md"><b>API 參考</b></a>　・　
<a href="docs/規格.md"><b>規格</b></a>　・　
<a href="AGENTS.md"><b>AI 開工指引</b></a>　・　
<a href="https://github.com/haomaitw/myluxcar-community"><b>社群</b></a>
</p>

[![自動檢查](https://github.com/haomaitw/myluxcar-sdk/actions/workflows/build.yml/badge.svg)](https://github.com/haomaitw/myluxcar-sdk/actions/workflows/build.yml)

# MyLuxCar 開放標準 1.0（草案）

為 MyLuxCar 製作 App、中控小工具與儀表小工具。任何人都可以參與。

![中控小工具](images/center.png)

![儀表小工具](images/cluster.png)

圖片由預覽工具產生，並非車上實拍。

> **標準為 1.0 草案。** 車機測試版 1.0.7 起可於車上試用（該版本尚待發佈），步驟見[車上試用](docs/車上試用.md)。尚未開放送審。

## 運作方式

1. App 在自己的程序中決定要顯示的內容，例如標題、數值、進度。
2. 車機檢查內容是否符合標準。
3. 桌面以固定元件繪製卡片。

第三方程式不會載入桌面或儀表。App 逾時或結束時，只影響它自己的卡片。

## 開始

需要 JDK 17 以上與 Android SDK（platform 33 以上、build-tools 34 以上）。

```bash
./build.sh
```

完成後即可建立自己的專案：

```bash
./mlc new my-widget com.example.mywidget 我的小工具 center
```

三個範例的安裝檔位於 `out/`，預覽圖位於 `out/preview/`。

## 第一個小工具

```java
public static WidgetContent build(WidgetRequest r) {
    Integer km = r.car.integer(CarField.RANGE);          // 未同意或讀不到時為 null
    return WidgetContent.titled("續航")
            .value(km == null ? null : String.valueOf(km))
            .unit("km");
}
```

<img src="images/first-widget.png" alt="續航小工具的深色與淺色預覽" width="100%">

完整步驟見[教學：第一個小工具](docs/第一個小工具.md)。使用 AI 工具開發時，請先讓它閱讀 [AGENTS.md](AGENTS.md)。

## 文件

| 內容 | 文件 |
|---|---|
| 10 分鐘完成第一個小工具 | [教學：第一個小工具](docs/第一個小工具.md) |
| 於自己的車輛試用 | [車上試用](docs/車上試用.md) |
| 類別、方法、尺寸與車輛資料一覽 | [API 參考](docs/API參考.md) |
| 從範例開始製作自己的 App 或小工具 | [開發指引](docs/開發指引.md) |
| 清單檔、內容欄位、尺寸、資料、限制 | [規格](docs/規格.md) |
| 版面、文字、色彩、行駛中的呈現方式 | [設計準則](docs/設計準則.md) |
| 測試清單、送審清單、審核與下架 | [測試與送審](docs/測試與送審.md) |
| 提出修改、版本規則、共同維護 | [共同維護](docs/共同維護.md) |

## 範例

| 專案 | 示範內容 |
|---|---|
| [app-parking](examples/app-parking) | App：半屏與全螢幕版面、深淺色、讀取一項車輛資料、不在背景執行 |
| [widget-departure](examples/widget-departure) | 中控小工具：倒數、三種尺寸、點選後開啟設定 |
| [widget-trip](examples/widget-trip) | 儀表小工具：進度、三種尺寸、缺少資料時的呈現 |

## 相關專案

可自由選用，不是送審的必要條件。

| 專案 | 用途 |
|---|---|
| [myluxcar-ui](https://github.com/haomaitw/myluxcar-ui) | App 畫面用的按鈕、滑桿、視窗、動效與圖示 |
| [myluxcar-community](https://github.com/haomaitw/myluxcar-community) | 專案總覽、參與方式與投稿規範 |
| [myluxcar-installer](https://github.com/haomaitw/myluxcar-installer) | 個人化介面的電腦安裝程式與教學 |
| [myluxcar-lrc](https://github.com/haomaitw/myluxcar-lrc) | 同步歌詞解析與播放計時，不含歌詞 |

## 參與

- 發現錯誤或想提出新想法：到 **Issues** 選擇表單。
- 想修改內容：先開 Issue 討論，再送出 Pull Request，見[共同維護](docs/共同維護.md)。
- 安全問題：請私下回報，見 [SECURITY](SECURITY.md)。

請勿張貼車牌、車身號碼、位置、帳號或電話。

## 不開放的項目

- 車輛控制：車門、車窗、燈光、空調、駕駛輔助、煞車、轉向與車輛匯流排。
- 識別資料：車牌、車身號碼、帳號、電話、精確位置。
- 鏡頭影像與原廠警示。

以上項目不接受申請。

## 聲明

MyLuxCar 為獨立開發，與車廠無隸屬或合作關係。第三方 App 由各開發者負責。

程式採 [Apache License 2.0](LICENSE)，各部分的授權見[授權範圍](NOTICE.md)。
