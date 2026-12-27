package app.myluxcar.render;

/** 繪圖介面。電腦用 Java2D、車機用 Canvas 各實作一份；版面計算只有 CardRenderer 這一份。 */
public interface Painter {
    enum Face { NUMBER, MEDIUM, REGULAR }
    float measure(String text, Face face, float px);
    /** y 是基線。 */
    void text(String text, float x, float y, Face face, float px, int argb);
    void fillRound(float l, float t, float r, float b, float radius, int argb);
    void strokeRound(float l, float t, float r, float b, float radius, float width, int argb);
    /** pathData 的座標系為 0 -960 960 960；畫進以 (x, y) 為左上角、邊長 size 的方框。 */
    void icon(String pathData, float x, float y, float size, int argb);
}
