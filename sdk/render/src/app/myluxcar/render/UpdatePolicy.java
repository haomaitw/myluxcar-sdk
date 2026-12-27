package app.myluxcar.render;

/**
 * 單一小工具的更新節奏與故障處理（純計算，不含計時器，可用假時鐘測試）。
 * 時間一律是上電後的單調時間（毫秒）；下電後呼叫 reset，不沿用舊狀態。
 * 出錯只延後重試，不永久停用：下次上電一定重新嘗試。
 */
public final class UpdatePolicy {
    private static final long[] BACKOFF_MS = {5 * 60_000L, 15 * 60_000L, 60 * 60_000L};
    static final int FAILS_TO_CLOSE = 3;

    private final long refreshMs, ttlDefaultMs;
    private long lastAsk = Long.MIN_VALUE / 2, askedAt = -1, contentAt = -1, ttlMs, retryAt;
    private int fails, level;
    private boolean visible, powered = true;

    public UpdatePolicy(int refreshSeconds, boolean cluster) {
        int min = cluster ? app.myluxcar.sdk.Spec.REFRESH_MIN_CLUSTER_S : app.myluxcar.sdk.Spec.REFRESH_MIN_CENTER_S;
        refreshMs = Math.max(min, Math.min(app.myluxcar.sdk.Spec.REFRESH_MAX_S, refreshSeconds)) * 1000L;
        ttlDefaultMs = refreshMs * 3;
    }

    public void visible(boolean v) { visible = v; }

    /** 下電：放棄等待中的要求，之後 due 一律為 false。 */
    public void power(boolean on) { if (powered != on) { reset(); powered = on; } }
    private void reset() { lastAsk = Long.MIN_VALUE / 2; askedAt = -1; contentAt = -1; fails = 0; level = 0; retryAt = 0; }

    /** 現在要不要向 App 要一次內容。 */
    public boolean due(long t) {
        if (!powered || !visible || askedAt >= 0) return false;
        if (closed()) return t >= retryAt;
        return t - lastAsk >= (fails > 0 ? Math.min(refreshMs, 30_000L) : refreshMs);
    }
    /** 還要多久才需要再看一次（毫秒）；-1 表示不用排程。 */
    public long nextIn(long t) {
        if (!powered || !visible || askedAt >= 0) return -1;
        long ask = closed() ? retryAt : lastAsk + (fails > 0 ? Math.min(refreshMs, 30_000L) : refreshMs);
        long n = Math.max(0, ask - t);
        if (!closed() && contentAt >= 0 && t - contentAt <= ttlMs) n = Math.min(n, contentAt + ttlMs + 1 - t);
        return n;
    }
    /** App 通知內容有變：最短間隔內忽略。 */
    public void changed(long t) { if (!closed() && fails == 0 && t - lastAsk >= app.myluxcar.sdk.Spec.NOTIFY_MIN_S * 1000L) lastAsk = Long.MIN_VALUE / 2; }

    public void asked(long t) { askedAt = t; lastAsk = t; }
    public boolean waiting() { return askedAt >= 0; }
    public boolean timedOut(long t) { return askedAt >= 0 && t - askedAt > app.myluxcar.sdk.Spec.REPLY_TIMEOUT_MS; }

    public void accepted(long t, int ttlSeconds) {
        askedAt = -1; contentAt = t; fails = 0; level = 0;
        ttlMs = ttlSeconds > 0 ? ttlSeconds * 1000L : ttlDefaultMs;
    }
    /** 逾時、程序結束或內容不合格。 */
    public void failed(long t) {
        askedAt = -1; fails++;
        if (closed()) { retryAt = t + BACKOFF_MS[Math.min(level, BACKOFF_MS.length - 1)]; level++; }
    }
    /** 收掉後還要多久才重試（毫秒）。 */
    public long retryIn(long t) { return closed() ? Math.max(0, retryAt - t) : 0; }
    public boolean closed() { return fails >= FAILS_TO_CLOSE; }

    public CardRenderer.State state(long t) {
        if (closed()) return CardRenderer.State.UNAVAILABLE;
        if (contentAt < 0) return fails == 0 ? CardRenderer.State.LOADING : CardRenderer.State.UNAVAILABLE;
        return t - contentAt > ttlMs ? CardRenderer.State.STALE : CardRenderer.State.NORMAL;
    }
}
