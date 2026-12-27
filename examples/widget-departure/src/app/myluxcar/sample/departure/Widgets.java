package app.myluxcar.sample.departure;

import app.myluxcar.sdk.WidgetContent;
import app.myluxcar.sdk.WidgetRequest;
import app.myluxcar.sdk.WidgetService;

import java.util.TimeZone;

public final class Widgets extends WidgetService {
    static final String PREFS = "departure", KEY = "at";

    @Override protected WidgetContent onUpdate(WidgetRequest r) {
        long at = getSharedPreferences(PREFS, MODE_PRIVATE).getLong(KEY, 0);
        return DepartureContent.build(r, at, TimeZone.getDefault());
    }
}
