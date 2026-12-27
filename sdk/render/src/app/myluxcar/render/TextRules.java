package app.myluxcar.render;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 文字規則：擋掉可能冒充警示、擾亂版面或導向外部網址的內容。 */
public final class TextRules {
    private TextRules() {}

    private static final Pattern URL = Pattern.compile("(?i)(://|www\\.|\\b[a-z0-9-]+\\.(com|net|org|tw|io|app|dev)\\b)");
    /** 行車警示與儀表數值屬於原廠，第三方內容不得使用。 */
    private static final Pattern RESERVED = Pattern.compile("警告|警示|危險|故障|異常|煞車|剎車|轉向|安全氣囊|安全帶|胎壓|碰撞|車道|盲點|時速|車速|km/h|限速|速限|檔位|立即停車|(?i:warning|danger|brake|airbag)");
    private static final String SYMBOL_OK = "°℃$^`+<=>~|";

    /** 全形算 1，半形算 0.5。 */
    public static double width(String s) {
        double w = 0;
        for (int i = 0; i < s.length(); ) { int c = s.codePointAt(i); i += Character.charCount(c); w += c < 0x250 || c == 0x2103 ? 0.5 : 1; }
        return w;
    }

    public static void check(List<Problem> out, String where, String s, double maxWidth, boolean cluster) {
        if (s.trim().isEmpty()) { err(out, where, "不可為空白"); return; }
        if (width(s) > maxWidth) err(out, where, "「" + s + "」超過 " + fmt(maxWidth) + " 個全形字");
        for (int i = 0; i < s.length(); ) {
            int c = s.codePointAt(i); i += Character.charCount(c);
            int t = Character.getType(c);
            boolean bad = t == Character.CONTROL || t == Character.FORMAT || t == Character.SURROGATE || t == Character.PRIVATE_USE || t == Character.UNASSIGNED
                    || t == Character.LINE_SEPARATOR || t == Character.PARAGRAPH_SEPARATOR
                    || ((t == Character.OTHER_SYMBOL || t == Character.MATH_SYMBOL || t == Character.MODIFIER_SYMBOL) && SYMBOL_OK.indexOf(c) < 0)
                    || (c >= 0xFE00 && c <= 0xFE0F) || c == 0x20E3;
            if (bad) { err(out, where, String.format("含有不允許的字元 U+%04X（控制字元、表情符號與圖形符號不可使用）", c)); break; }
        }
        if (URL.matcher(s).find()) err(out, where, "不可包含網址");
        Matcher r = RESERVED.matcher(s);
        if (r.find()) {
            if (cluster) err(out, where, "「" + r.group() + "」屬於行車警示或儀表數值用語，儀表小工具不可使用");
            else out.add(new Problem(Problem.Level.WARN, where, "「" + r.group() + "」可能被誤認為原廠警示，送審時會要求說明"));
        }
    }

    static void err(List<Problem> out, String where, String t) { out.add(new Problem(Problem.Level.ERROR, where, t)); }
    static String fmt(double d) { return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d); }
}
