package app.myluxcar.sample.parking;

/** 計費：未滿半小時以半小時計。純計算，可在電腦上測試。 */
public final class ParkingFee {
    private ParkingFee() {}

    public static long fee(long elapsedSec, int perHour) {
        if (elapsedSec <= 0 || perHour <= 0) return 0;
        long halves = (elapsedSec + 1799) / 1800;
        return (halves * perHour + 1) / 2;
    }
    public static String clock(long elapsedSec) {
        long m = Math.max(0, elapsedSec) / 60;
        return m / 60 + ":" + (m % 60 < 10 ? "0" : "") + m % 60;
    }
}
