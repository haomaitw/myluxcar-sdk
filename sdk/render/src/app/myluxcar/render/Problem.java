package app.myluxcar.render;

/** 檢查結果的一項。 */
public final class Problem {
    public enum Level { ERROR, WARN }
    public final Level level;
    public final String where, text;
    public Problem(Level level, String where, String text) { this.level = level; this.where = where; this.text = text; }
    @Override public String toString() { return (level == Level.ERROR ? "錯誤" : "提醒") + "  " + where + "：" + text; }
    public static boolean anyError(java.util.List<Problem> l) { for (Problem p : l) if (p.level == Level.ERROR) return true; return false; }
}
