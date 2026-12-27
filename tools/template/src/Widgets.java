package {{PKG}};

import app.myluxcar.sdk.WidgetContent;
import app.myluxcar.sdk.WidgetRequest;
import app.myluxcar.sdk.WidgetService;

/** 在背景執行緒執行，必須於 2 秒內完成；只讀取已儲存的資料。 */
public final class Widgets extends WidgetService {
    @Override protected WidgetContent onUpdate(WidgetRequest r) { return MainContent.build(r); }
}
