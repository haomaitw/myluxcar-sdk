# API 參考

套件 `app.myluxcar.sdk`，標準版本 1.0（草案）。限制的完整說明以[規格](規格.md)為準。

## WidgetService

小工具的進入點，一個 APK 只有一個。

| 方法 | 說明 |
|---|---|
| `WidgetContent onUpdate(WidgetRequest r)` | 由子類別實作。於背景執行緒呼叫，須在 2 秒內回傳；只讀取已儲存的資料，不可等待網路 |

## WidgetRequest

| 欄位 | 型別 | 說明 |
|---|---|---|
| `widgetId` | `String` | 清單檔中的小工具 `id` |
| `size` | `WidgetSize` | 這次要顯示的尺寸 |
| `dark` | `boolean` | 是否為深色 |
| `now` | `long` | 目前時間，epoch 秒 |
| `car` | `CarData` | 使用者已同意的車輛資料 |

## WidgetContent

| 方法 | 說明 |
|---|---|
| `titled(String)` | 建立內容並設定標題，必要 |
| `value(String)` | 主數值；`null` 顯示「--」 |
| `unit(String)` | 單位，須搭配 `value` |
| `caption(String)` | 說明，須搭配 `value` |
| `progress(int)` | 進度 0 至 100，須搭配 `value` |
| `countdownTo(long)` | 倒數至指定時間（epoch 秒），由桌面每分鐘更新 |
| `elapsedSince(long)` | 自指定時間起計時，由桌面每分鐘更新 |
| `row(String label, String value, String unit)` | 加入一列；`value` 為 `null` 顯示「--」 |
| `icon(String)` | 圖示名稱；儀表與 `1x1` 不可使用 |
| `validFor(int)` | 內容有效秒數，預設為更新間隔的 3 倍 |

## WidgetSize

| `id` | 位置 | 可見範圍（px） | 有主數值時的列數 | 僅清單時的列數 | 說明或進度 |
|---|---|---|---|---|---|
| `1x1` | 中控 | 184 × 184 | 0 | 不可 | 不可 |
| `2x1` | 中控 | 388 × 184 | 0 | 2 | 擇一 |
| `3x1` | 中控 | 592 × 184 | 2 | 2 | 擇一 |
| `2x2` | 中控 | 388 × 388 | 2 | 4 | 可同時 |
| `c1x2` | 儀表 | 290 × 169 | 0 | 不可 | 不可 |
| `c1x3` | 儀表 | 290 × 264 | 0 | 不可 | 可同時 |
| `c2x3` | 儀表 | 600 × 264 | 2 | 3 | 可同時 |

程式中以 `r.size.rowsWithValue`、`rowsOnly`、`footer`、`both` 判斷，不需自行記錄。

## CarData 與 CarField

全部唯讀。未同意、讀不到或超出合理範圍時回傳 `null`。

| `CarField` | 清單檔 `field` | 讀取方式 | 內容 |
|---|---|---|---|
| `BATTERY` | `battery` | `integer`／`number` | 電量，% |
| `RANGE` | `range` | `integer`／`number` | 續航里程，km |
| `CHARGING` | `charging` | `flag` | 是否充電中 |
| `PARKED` | `parked` | `flag` | 是否停在 P 檔 |
| `TRIP` | `trip` | `number` | 本次行程里程，km |
| `OUTSIDE_TEMP` | `outside_temp` | `number` | 車外溫度，°C |
| `LOCATION_COARSE` | `location_coarse` | `coarseLocation` | 概略位置，約 1 公里；第一版尚未提供 |

不提供車輛控制、車牌、車身號碼、帳號、精確位置與鏡頭影像，亦不接受申請。

## CarDataClient

供 App 本身的畫面使用。

| 方法 | 說明 |
|---|---|
| `read(Context, Callback, CarField...)` | 讀取車輛資料，間隔至少 10 秒，僅限畫面顯示期間 |
| `widgetChanged(Context, String widgetId)` | 通知桌面內容有變，間隔至少 30 秒 |

`Callback.onResult(CarData data, String error)`：`error` 為 `null` 代表成功，其他值如下。

| 值 | 意義 |
|---|---|
| `unavailable` | 桌面不存在或未回應 |
| `denied` | 使用者未同意 |
| `too_often` | 讀取過於頻繁 |
| `background` | App 不在畫面上 |

## MlcTheme 與 MlcViews

協助 App 畫面與車上風格一致，可選用。

| 項目 | 說明 |
|---|---|
| `MlcTheme.of(Context)` | 依系統深淺色取得色彩 |
| `MlcTheme.TITLE`／`KEY`／`CONTROL`／`BODY` | 字級 44／38／32／28 px |
| `MlcTheme.TOUCH_MIN` | 最小觸控尺寸 72 px |
| `MlcViews.text`／`card`／`button`／`selected` | 文字、卡片、按鈕與選取狀態 |

需要更多元件時，請使用 [myluxcar-ui](https://github.com/haomaitw/myluxcar-ui)。
