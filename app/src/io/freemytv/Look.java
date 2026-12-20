package io.freemytv;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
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

    /** For pixel art: scaled without smoothing (Android filters bitmaps by default from Android 9 on). */
    static Paint sharp() {
        Paint p = new Paint();
        p.setFilterBitmap(false);
        p.setAntiAlias(false);
        p.setDither(false);
        return p;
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
        float cell = size / TV[0].length();
        grid(c, TV, cx - size / 2, cy - cell * TV.length / 2, cell, 0, p, INK, CORAL, TEAL);
    }

    /** The logo: the little TV, then "Lollygag TV" in the pixel font; `cy` is the line's middle. Returns its width. */
    static float logo(Canvas c, float left, float cy, float height, Paint squares, Paint title) {
        float size = height * TV[0].length() / TV.length;
        tv(c, left + size / 2, cy, size, squares);
        float x = left + size + height * 0.45f;
        c.drawText("Lollygag", x, cy + capHalf(title), title);
        x += title.measureText("Lollygag ");
        int ink = title.getColor();
        title.setColor(CORAL);
        c.drawText("TV", x, cy + capHalf(title), title);
        title.setColor(ink);
        return x + title.measureText("TV") - left;
    }

    private static float capHalf(Paint p) {
        Paint.FontMetrics m = p.getFontMetrics();
        return -m.ascent * 0.36f;
    }

    /**
     * Draws a picture written as text, one square per character: '#' in `ink`, 'o' in `accent`, '+' in `third`, '.'
     * left empty. `gap` leaves that much between the squares (0: solid).
     */
    static void grid(Canvas c, String[] rows, float left, float top, float cell, float gap, Paint p, int ink, int accent, int third) {
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                char ch = rows[y].charAt(x);
                if (ch == '.') continue;
                p.setColor(ch == 'o' ? accent : ch == '+' ? third : ink);
                if (Color.alpha(p.getColor()) == 0) continue;
                c.drawRect(left + x * cell, top + y * cell, left + (x + 1) * cell - gap, top + (y + 1) * cell - gap, p);
            }
        }
    }

    // MARK: - The clock's digits, 3 × 5 like a game's score: thick enough to read from the sofa

    private static final String[][] DIGITS = {
        {"###", "#.#", "#.#", "#.#", "###"}, {".#.", "##.", ".#.", ".#.", "###"}, {"###", "..#", "###", "#..", "###"},
        {"###", "..#", "###", "..#", "###"}, {"#.#", "#.#", "###", "..#", "..#"}, {"###", "#..", "###", "..#", "###"},
        {"###", "#..", "###", "#.#", "###"}, {"###", "..#", "..#", "..#", "..#"}, {"###", "#.#", "###", "#.#", "###"},
        {"###", "#.#", "###", "..#", "###"},
    };
    private static final String[] COLON = {".", "#", ".", "#", "."};

    private static String[] glyph(char ch) {
        if (ch >= '0' && ch <= '9') return DIGITS[ch - '0'];
        return ch == ':' ? COLON : null;
    }

    /** Width of `text` in squares of `cell`: one square between glyphs, two for anything else (a space, AM/PM). */
    static float digitsWidth(String text, float cell) {
        int n = 0;
        for (int i = 0; i < text.length(); i++) {
            String[] g = glyph(text.charAt(i));
            n += (g == null ? 2 : g[0].length()) + (i < text.length() - 1 ? 1 : 0);
        }
        return n * cell;
    }

    /** The time in square digits, 5 squares high, its bottom on `baseline`, with the cards' hard shadow under it. */
    static void digits(Canvas c, String text, float left, float baseline, float cell, int ink, Paint p) {
        float top = baseline - 5 * cell, gap = 0, drop = cell / 4;
        for (int pass = 0; pass < 2; pass++) {
            float x = left + (pass == 0 ? drop : 0), y = top + (pass == 0 ? drop : 0);
            int color = pass == 0 ? SHADOW : ink;
            for (int i = 0; i < text.length(); i++) {
                String[] g = glyph(text.charAt(i));
                if (g == null) { x += 3 * cell; continue; }
                grid(c, g, x, y, cell, gap, p, color, color, color);
                x += (g[0].length() + 1) * cell;
            }
        }
    }

    // MARK: - Icons, 12 squares wide

    private static final String[] FILM = {
        "############", "#.##.##.##.#", "############", "#..........#", "#..........#",
        "#..........#", "#..........#", "############", "#.##.##.##.#", "############"};
    private static final String[] NOTE = {
        "....########", "....########", "....#......#", "....#......#", "....#......#",
        "....#......#", "..###....###", ".####...####", ".####...####", "..##.....##."};
    private static final String[] MOON = {
        "....###.....", "..###.....o.", ".###.....ooo", ".##.......o.", "###.........", "###.........",
        "###.........", ".###......##", ".#####..####", "..########..", "....####...."};
    private static final String[] MUTE = {
        "....#.......", "...##.......", "..###..o...o", "####...oo.oo", "####....ooo.",
        "####....ooo.", "####...oo.oo", "..###..o...o", "...##.......", "....#......."};
    private static final String[] SPEAKER = {
        ".##########.", ".#........#.", ".#...##...#.", ".#........#.", ".#..####..#.", ".#.##..##.#.",
        ".#.#....#.#.", ".#.##..##.#.", ".#..####..#.", ".#........#.", ".##########."};
    private static final String[] BULB = {
        "....####....", "..##oooo##..", ".#oooooooo#.", ".#oooooooo#.", ".#oooooooo#.",
        "..#oooooo#..", "...#oooo#...", "....####....", "....####....", ".....##....."};
    private static final String[] BARS = {
        ".........oo.", "...##....oo.", "...##....oo.", "...##.##.oo.", "##.##.##.oo.",
        "##.##.##.oo.", "##.##.##.oo.", "##.##.##.oo.", "............", "############"};
    private static final String[] PLAY = {
        "..#.........", "..###.......", "..#####.....", "..#######...", "..#########.",
        "..#######...", "..#####.....", "..###.......", "..#........."};
    private static final String[] SCREEN = {
        "############", "#..........#", "#..........#", "#..........#", "#..........#",
        "#..........#", "############", "....####....", "..########.."};
    private static final String[] APPS = {
        ".##..##..##.", ".##..##..##.", "............", "............", ".##..##..##.",
        ".##..##..##.", "............", "............", ".##..##..##.", ".##..##..##."};
    private static final String[] GEAR = {
        "....####....", ".##.####.##.", ".##########.", "..###..###..", "####....####", "###......###",
        "###......###", "####....####", "..###..###..", ".##########.", ".##.####.##.", "....####...."};
    private static final String[] SLIDERS = {
        ".ooo........", "############", ".ooo........", "............", ".......ooo..", "############",
        ".......ooo..", "............", "...ooo......", "############", "...ooo......"};
    static final String[] HEART = {".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."};
    private static final String[] PLUG = {
        "............", "############", "#..........#", "#.########.#", "#..........#",
        ".##########.", "..########..", "....####....", "....####....", "....####...."};
    private static final String[] BAG = {
        "....####....", "...#....#...", "...#....#...", "############", "#..........#",
        "#..o....o..#", "#..........#", "#..........#", "#..........#", "############"};
    private static final String[] STACK = {
        "..########..", "............", ".##########.", "............", "############",
        "#..........#", "#..........#", "#..........#", "#..........#", "############"};

    static final int LAVENDER = 0xFF9D8FE0;

    /** A pixel icon and its colours: '#' squares in `main`, 'o' in `accent` (0: as the tile says, a lamp's light). */
    static final class Icon {
        final String[] rows;
        final int main, accent;

        Icon(String[] rows, int main, int accent) {
            this.rows = rows;
            this.main = main;
            this.accent = accent;
        }
    }

    private static final Icon I_FILM = new Icon(FILM, CORAL, CORAL), I_BARS = new Icon(BARS, TEAL, AMBER),
            I_NOTE = new Icon(NOTE, LAVENDER, LAVENDER), I_MOON = new Icon(MOON, AMBER, INK), I_MUTE = new Icon(MUTE, INK, CORAL),
            I_SPEAKER = new Icon(SPEAKER, LAVENDER, LAVENDER), I_BULB = new Icon(BULB, INK, 0), I_PLAY = new Icon(PLAY, TEAL, TEAL),
            I_SCREEN = new Icon(SCREEN, TEAL, TEAL), I_PLUG = new Icon(PLUG, AMBER, AMBER), I_APPS = new Icon(APPS, TEAL, TEAL),
            I_GEAR = new Icon(GEAR, MUTED, MUTED), I_SLIDERS = new Icon(SLIDERS, INK, CORAL), I_STACK = new Icon(STACK, LAVENDER, LAVENDER),
            I_BAG = new Icon(BAG, AMBER, CORAL);

    /**
     * The pixel icon for a tile: by the Home Assistant icon (mdi:…) when it has one, else by the symbol upstream gives
     * it. null: none drawn here, upstream's symbol stays.
     */
    static Icon icon(String mdi, String symbol) {
        String m = mdi == null ? "" : mdi;
        if (m.contains("movie") || m.contains("film") || m.contains("theater")) return I_FILM;
        if (m.contains("music-box") || m.contains("equalizer") || m.contains("waveform")) return I_BARS;
        if (m.contains("music")) return I_NOTE;
        if (m.contains("night") || m.contains("sleep") || m.contains("moon")) return I_MOON;
        if (m.contains("volume-off") || m.contains("mute")) return I_MUTE;
        if (m.contains("speaker")) return I_SPEAKER;
        if (m.contains("lightbulb") || m.contains("lamp")) return I_BULB;
        switch (symbol == null ? "" : symbol) {
            case "lightbulb": return I_BULB;
            case "play": return I_PLAY;
            case "tv": case "live_tv": return I_SCREEN;
            case "hdmi": return I_PLUG;
            case "store": case "shopping_bag": return I_BAG;
            case "apps": return I_APPS;
            case "settings": return I_GEAR;
            case "tv_settings": return I_SLIDERS;
            case "recents": return I_STACK;
            default: return null;
        }
    }

    /**
     * An icon centred on (cx, cy), `size` wide, in its colours; `focus` (0 to 1) darkens it onto the coral of a focused
     * tile, `light` fills a lamp's bulb (0: off, an outline).
     */
    static void icon(Canvas c, Icon icon, float cx, float cy, float size, float focus, int light, Paint p) {
        float cell = size / 12;
        int main = mix(icon.main, GROUND, focus), accent = icon.accent == 0 ? light : mix(icon.accent, GROUND, focus);
        grid(c, icon.rows, cx - size / 2, cy - cell * icon.rows.length / 2, cell, 0, p, main, accent, accent);
    }

    static int mix(int a, int b, float t) {
        if (t <= 0) return a;
        if (t >= 1) return b;
        int r = (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t), g = (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t);
        int bl = (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t), al = (int) (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * t);
        return Color.argb(al, r, g, bl);
    }

    // MARK: - The equalizer before what's playing

    /** Its width for blocks of `cell`: 4 columns with a gap of one block. */
    static float equalizerWidth(float cell) {
        return 7 * cell;
    }

    /**
     * Four columns of up to four blocks standing on `base`, teal then amber then coral at the top, like a hi-fi's level
     * meter. Moving, each column takes a new height every `step` ms (no smooth motion: the screen is only redrawn then).
     */
    static void equalizer(Canvas c, float x, float base, float cell, long now, boolean moving, Paint p) {
        long step = now / 250;
        for (int col = 0; col < 4; col++) {
            int level = moving ? 1 + (int) (((step + col * 7) * 2654435761L >>> 13) % 4) : 2 + col % 2;
            for (int b = 0; b < level; b++) {
                p.setColor(b == 3 ? CORAL : b == 2 ? AMBER : TEAL);
                float bx = x + col * 2 * cell * 0.9f, by = base - (b + 1) * cell;
                c.drawRect(bx, by, bx + cell * 1.2f, by + cell * 0.8f, p);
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
