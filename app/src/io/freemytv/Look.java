package io.freemytv;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * Lollygag 98 (look=lollygag98 in config.properties): the house's Home Assistant theme on the TV. Inspired by NEC's
 * PC-98 and 16-bit games: a plum-grey ground with a dot screen, flat cards with a hard offset shadow instead of glass,
 * pixel titles (Pixelify Sans) and Chakra Petch for the rest. The colours are the house theme's.
 * Without it, everything stays as upstream draws it.
 */
final class Look {
    private Look() {}

    static final boolean RETRO = "lollygag98".equals(Config.LOOK);

    static final int GROUND = 0xFF1C1A24, DOT = 0xFF37324A, CARD = 0xFF26232F, EDGE = 0xFF3D3749, SHADOW = 0xFF110F16;
    static final int INK = 0xFFECE3D0, MUTED = 0xFFA89FB3, CORAL = 0xFFE0787A, TEAL = 0xFF6FC2B4, AMBER = 0xFFE9B65F;
    /** Corners at 1080p: the theme's 6 px, a little more on the big shelf tiles. */
    static final float RADIUS = 8;

    /** Upstream's night text in the theme's colours: white becomes cream, the greys its lavender grey; alpha kept. */
    static int ink(int color) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF, alpha = color & 0xFF000000;
        if (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) > 10) return color;   // a real colour: left alone
        if (r >= 0xE0) return alpha | (INK & 0xFFFFFF);
        if (r >= 0x70) return alpha | (MUTED & 0xFFFFFF);
        return color;
    }

    /** The ground: one 16 × 16 tile (at 1080p) with a dot in its corner, repeated. */
    static Shader dots(int screenHeight) {
        int step = Math.max(8, Math.round(16 * screenHeight / 1080f));
        Bitmap tile = Bitmap.createBitmap(step, step, Bitmap.Config.ARGB_8888);
        tile.eraseColor(GROUND);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(DOT);
        new Canvas(tile).drawCircle(2, 2, Math.max(1, step / 9f), p);   // seen from the sofa, not only up close
        return new BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
    }

    /** A hard shadow already moved where it falls. */
    static void shadow(Canvas c, RectF r, float radius, Paint fill) {
        fill.setColor(SHADOW);
        c.drawRoundRect(r, radius, radius, fill);
    }

    static Paint ringPaint() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(CORAL);
        return p;
    }

    /** The coral frame around what has focus, a little outside it; `amount` fades it in with the focus. */
    static void ring(Canvas c, RectF r, float radius, float unit, float amount, Paint ring) {
        float gap = 5 * unit;
        ring.setStrokeWidth(3 * unit);
        ring.setAlpha(Math.round(255 * Math.min(1, amount)));
        c.drawRoundRect(r.left - gap, r.top - gap, r.right + gap, r.bottom + gap, radius + gap, radius + gap, ring);
    }

    /**
     * The settings' picture: a little CRT with its antennas, drawn square by square ('#' body, 'o' screen, '+' knob),
     * centred on (cx, cy), `size` wide.
     */
    private static final String[] TV = {
        "...#.......#....",
        "....#.....#.....",
        ".....#...#......",
        "......#.#.......",
        "################",
        "#..............#",
        "#.oooooooooo...#",
        "#.oooooooooo.+.#",
        "#.oooooooooo...#",
        "#.oooooooooo.+.#",
        "#.oooooooooo...#",
        "#..............#",
        "################",
        "..##........##..",
    };

    static void tv(Canvas c, float cx, float cy, float size, Paint p) {
        float cell = size / TV[0].length(), left = cx - size / 2, top = cy - cell * TV.length / 2;
        for (int y = 0; y < TV.length; y++) {
            for (int x = 0; x < TV[y].length(); x++) {
                char ch = TV[y].charAt(x);
                if (ch == '.') continue;
                p.setColor(ch == 'o' ? CORAL : ch == '+' ? TEAL : INK);
                c.drawRect(left + x * cell, top + y * cell, left + (x + 1) * cell, top + (y + 1) * cell, p);
            }
        }
    }

    /** A card: its hard shadow down and to the right, the face, a 2 px edge. `unit` is one pixel at 1080p. */
    static void card(Canvas c, RectF r, float unit, float alpha, Paint fill, Paint edge) {
        float radius = Math.min(6 * unit, Math.min(r.width(), r.height()) / 2), off = 4 * unit;
        int a = Math.round(255 * Math.max(0, Math.min(1, alpha)));
        fill.setColor(SHADOW);
        fill.setAlpha(a);
        c.save();
        c.translate(off, off);
        c.drawRoundRect(r, radius, radius, fill);
        c.restore();
        fill.setColor(CARD);
        fill.setAlpha(a);
        c.drawRoundRect(r, radius, radius, fill);
        edge.setColor(EDGE);
        edge.setAlpha(a);
        edge.setStrokeWidth(2 * unit);
        c.drawRoundRect(r, radius, radius, edge);
    }
}
