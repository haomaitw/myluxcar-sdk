package {{PKG}};

import app.myluxcar.sdk.CarField;
import app.myluxcar.sdk.WidgetContent;
import app.myluxcar.sdk.WidgetRequest;

/** 將資料換成內容。不使用 Android 類別，因此可在電腦上直接產生預覽。 */
public final class MainContent {
    private MainContent() {}

    public static WidgetContent build(WidgetRequest r) {
        Integer soc = r.car.integer(CarField.BATTERY);                          // 未同意或讀不到時為 null
        WidgetContent c = WidgetContent.titled("電量");
        c.value(soc == null ? null : String.valueOf(soc)).unit("%");              // null 會顯示「--」
        return c;
    }
}
