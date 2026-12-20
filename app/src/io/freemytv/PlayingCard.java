package io.freemytv;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.TextUtils;

/**
 * Lollygag 98's "now playing" card, on the home screen and the screensaver: the cover (a big pixel note without one),
 * a pixel equalizer, "EN ÉCOUTE", the title big and the rest of the line (artist · player) under it. fit() cuts the
 * text when it changes, never while drawing.
 */
final class PlayingCard {
    static final float H = 136, TEXT_W = 640;
    private static final Look.Icon NOTE = Look.icon("mdi:music", null);

    private final float k;
    private final TextPaint title, sub;
    private final Paint head, fill = new Paint(Paint.ANTI_ALIAS_FLAG), edge = Look.ringPaint(), art = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF(), artBox = new RectF();
    private String shownTitle = "", shownSub = "";

    /** `k` is one pixel at 1080p. */
    PlayingCard(float k) {
        this.k = k;
        title = new TextPaint(Ui.text(Ui.semibold, 36 * k, Look.INK));
        sub = new TextPaint(Ui.text(Ui.regular, 25 * k, Look.MUTED));
        head = Ui.text(Ui.displaySemibold, 22 * k, Look.CORAL);
    }

    /** `line` is "Title · Artist · Player" as NowPlaying gives it, `name` the title alone (or null). */
    void fit(String line, String name) {
        String t = name == null || name.isEmpty() ? line : name;
        String rest = line.startsWith(t) ? line.substring(t.length()).replaceFirst("^\\s*·\\s*", "") : "";
        shownTitle = TextUtils.ellipsize(t, title, TEXT_W * k, TextUtils.TruncateAt.END).toString();
        shownSub = TextUtils.ellipsize(rest, sub, TEXT_W * k, TextUtils.TruncateAt.END).toString();
    }

    /** The card's width once fitted: just what its text needs, for a card that is centred. */
    float width() {
        float text = Math.max(Math.max(title.measureText(shownTitle), sub.measureText(shownSub)), 260 * k);
        return (H - 36) * k + 18 * k * 2 + 24 * k + text + 30 * k;
    }

    /** The card itself; the equalizer is drawn apart (equalizer()), since it moves while the rest stays. */
    void draw(Canvas c, float left, float top, float width, Bitmap cover) {
        float pad = 18 * k, side = H * k - 2 * pad;
        box.set(left, top, left + width, top + H * k);
        Look.card(c, box, k, 1, fill, edge);
        artBox.set(left + pad, top + pad, left + pad + side, top + pad + side);
        if (cover != null) {
            c.drawBitmap(cover, null, artBox, art);
        } else {
            fill.setColor(Look.EDGE);
            c.drawRect(artBox, fill);
            Look.icon(c, NOTE, artBox.centerX(), artBox.centerY(), side * 0.55f, 0, 0, fill);
        }
        float x = textLeft(left);
        c.drawText("EN ÉCOUTE", x + Look.equalizerWidth(6 * k) + 14 * k, top + pad + 24 * k, head);
        c.drawText(shownTitle, x, top + pad + 68 * k, title);
        c.drawText(shownSub, x, top + pad + 98 * k, sub);
    }

    /** The pixel equalizer, in its place on a card drawn at (left, top). */
    void equalizer(Canvas c, float left, float top, boolean moving, long now) {
        Look.equalizer(c, textLeft(left), top + 18 * k + 26 * k, 6 * k, now, moving, fill);
    }

    private float textLeft(float left) {
        return left + 18 * k + (H * k - 36 * k) + 24 * k;
    }
}
