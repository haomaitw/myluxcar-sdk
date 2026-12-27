package app.myluxcar.sdk;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 嚴格的 JSON 讀寫：限制深度、不收重複鍵、不收註解與多餘逗號。電腦與車機共用，不依賴其他程式庫。 */
public final class Json {
    private static final int MAX_DEPTH = 8;
    private final String s;
    private int i;

    private Json(String s) { this.s = s; }

    public static final class BadJson extends Exception {
        public BadJson(String m) { super(m); }
    }

    /** 回傳 Map、List、String、Long、Double、Boolean 或 null。 */
    public static Object parse(String text) throws BadJson {
        if (text == null) throw new BadJson("沒有內容");
        Json j = new Json(text.startsWith("\uFEFF") ? text.substring(1) : text);
        Object o = j.value(0);
        j.ws();
        if (j.i != j.s.length()) throw j.bad("結尾有多餘的內容");
        return o;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String text) throws BadJson {
        Object o = parse(text);
        if (!(o instanceof Map)) throw new BadJson("最外層必須是物件");
        return (Map<String, Object>) o;
    }

    private BadJson bad(String m) {
        int line = 1;
        for (int k = 0; k < i && k < s.length(); k++) if (s.charAt(k) == '\n') line++;
        return new BadJson("第 " + line + " 行：" + m);
    }
    private void ws() { while (i < s.length() && " \t\r\n".indexOf(s.charAt(i)) >= 0) i++; }
    private char peek() throws BadJson { if (i >= s.length()) throw bad("內容不完整"); return s.charAt(i); }
    private void lit(String w) throws BadJson { if (!s.startsWith(w, i)) throw bad("無法辨識的值"); i += w.length(); }

    private Object value(int depth) throws BadJson {
        if (depth > MAX_DEPTH) throw bad("層數過多");
        ws();
        char c = peek();
        switch (c) {
            case '{': {
                i++;
                Map<String, Object> m = new LinkedHashMap<>();
                ws();
                if (peek() == '}') { i++; return m; }
                while (true) {
                    ws();
                    if (peek() != '"') throw bad("鍵必須是字串");
                    String k = string();
                    ws();
                    if (peek() != ':') throw bad("鍵的後面缺少冒號");
                    i++;
                    Object v = value(depth + 1);
                    if (m.containsKey(k)) throw bad("重複的鍵「" + k + "」");
                    m.put(k, v);
                    ws();
                    char n = peek(); i++;
                    if (n == '}') return m;
                    if (n != ',') throw bad("缺少逗號或右括號");
                }
            }
            case '[': {
                i++;
                List<Object> l = new ArrayList<>();
                ws();
                if (peek() == ']') { i++; return l; }
                while (true) {
                    l.add(value(depth + 1));
                    ws();
                    char n = peek(); i++;
                    if (n == ']') return l;
                    if (n != ',') throw bad("缺少逗號或右括號");
                }
            }
            case '"': return string();
            case 't': lit("true"); return Boolean.TRUE;
            case 'f': lit("false"); return Boolean.FALSE;
            case 'n': lit("null"); return null;
            default: return number();
        }
    }

    private String string() throws BadJson {
        i++;
        StringBuilder b = new StringBuilder();
        while (true) {
            char c = peek(); i++;
            if (c == '"') return b.toString();
            if (c < 0x20) throw bad("字串內有控制字元");
            if (c != '\\') { b.append(c); continue; }
            char e = peek(); i++;
            switch (e) {
                case '"': case '\\': case '/': b.append(e); break;
                case 'n': b.append('\n'); break;
                case 't': b.append('\t'); break;
                case 'r': b.append('\r'); break;
                case 'b': b.append('\b'); break;
                case 'f': b.append('\f'); break;
                case 'u': {
                    int v = 0;
                    for (int k = 0; k < 4; k++) {
                        int d = Character.digit(peek(), 16);
                        if (d < 0) throw bad("\\u 後面必須是四位十六進位");
                        v = v * 16 + d; i++;
                    }
                    b.append((char) v);
                    break;
                }
                default: throw bad("不支援的跳脫字元");
            }
        }
    }

    private Object number() throws BadJson {
        java.util.regex.Matcher m = NUM.matcher(s).region(i, s.length());
        if (!m.lookingAt()) throw bad("無法辨識的值");
        i = m.end();
        String t = m.group();
        try {
            if (t.indexOf('.') < 0 && t.indexOf('e') < 0 && t.indexOf('E') < 0) return Long.valueOf(t);
            Double d = Double.valueOf(t);
            if (d.isInfinite()) throw bad("數值過大");
            return d;
        } catch (NumberFormatException e) { throw bad("數值過大"); }
    }
    private static final java.util.regex.Pattern NUM = java.util.regex.Pattern.compile("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?");

    public static String write(Object o) { StringBuilder b = new StringBuilder(); write(b, o); return b.toString(); }

    private static void write(StringBuilder b, Object o) {
        if (o == null || o instanceof Boolean || o instanceof Long || o instanceof Integer) { b.append(o); return; }
        if (o instanceof Number) {
            double d = ((Number) o).doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) throw new IllegalArgumentException("數值無效");
            b.append(d); return;
        }
        if (o instanceof Map) {
            b.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) {
                if (!first) b.append(',');
                first = false;
                quote(b, String.valueOf(e.getKey())); b.append(':'); write(b, e.getValue());
            }
            b.append('}'); return;
        }
        if (o instanceof List) {
            b.append('[');
            boolean first = true;
            for (Object x : (List<?>) o) { if (!first) b.append(','); first = false; write(b, x); }
            b.append(']'); return;
        }
        quote(b, String.valueOf(o));
    }

    private static void quote(StringBuilder b, String t) {
        b.append('"');
        for (int k = 0; k < t.length(); k++) {
            char c = t.charAt(k);
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
            else b.append(c);
        }
        b.append('"');
    }
}
