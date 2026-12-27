package app.myluxcar.sample.trip;

import app.myluxcar.sdk.WidgetContent;
import app.myluxcar.sdk.WidgetRequest;
import app.myluxcar.sdk.WidgetService;

public final class Widgets extends WidgetService {
    static final String PREFS = "trip", KEY = "target";
    static final int DEFAULT_KM = 40;

    @Override protected WidgetContent onUpdate(WidgetRequest r) {
        return TripContent.build(r, getSharedPreferences(PREFS, MODE_PRIVATE).getInt(KEY, DEFAULT_KM));
    }
}
