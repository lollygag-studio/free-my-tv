package io.freemytv;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Crouton, the living room's croton, on the home screen (crouton= in config.properties, Lollygag 98 only): the same
 * pixel sprites as its Home Assistant dashboard (app/assets/crouton/, two frames per state, copied by
 * maison/crouton_images.py) and what it says. Its state sensor's "sprite" attribute picks the sprite; a second sensor,
 * after the comma, is its line. Read every POLL_MS while the home screen shows, through the drawer's server and token.
 */
final class Crouton {
    private Crouton() {}

    static final long POLL_MS = 60_000;
    /** A frame lasts this long, as on the dashboard's GIF... nearly: the home screen only wakes once a second at rest. */
    static final long FRAME_MS = 1000;
    private static final String[] ENTITIES = Config.CROUTON.trim().toLowerCase(Locale.ROOT).split("\\s*,\\s*");
    private static final String STATE = ENTITIES[0], LINE = ENTITIES.length > 1 ? ENTITIES[1] : "";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "crouton");
        t.setDaemon(true);
        return t;
    });

    /** What the home screen draws; replaced whole, so it never sees half of a change. */
    static final class Shown {
        final String state, line, sprite;
        final Bitmap[] frames;

        Shown(String state, String line, String sprite, Bitmap[] frames) {
            this.state = state;
            this.line = line;
            this.sprite = sprite;
            this.frames = frames;
        }
    }

    private static volatile Shown now;
    private static volatile String failed;

    static boolean offered() {
        return Look.RETRO && HomeAssistant.offered() && STATE.matches("sensor\\.[a-z0-9_]+")
                && (LINE.isEmpty() || LINE.matches("sensor\\.[a-z0-9_]+"));
    }

    /** The last one read, or null (not read yet, Home Assistant off, the server down at the first read). */
    static Shown now() {
        return now;
    }

    /** Reads the sensors off the main thread; `changed` runs on it when something shows differently. */
    static void read(Context c, Runnable changed) {
        final Context app = c.getApplicationContext();
        IO.execute(() -> {
            Shown was = now, next = null;
            try {
                if (HomeAssistant.on(app)) {
                    JSONObject o = HomeAssistant.state(app, STATE);
                    JSONObject a = o.optJSONObject("attributes");
                    String sprite = a == null ? "" : a.optString("sprite", "");
                    if (!sprite.matches("[a-z_]+")) sprite = "hors_ligne";
                    String line = LINE.isEmpty() ? "" : HomeAssistant.state(app, LINE).optString("state", "");
                    if (line.isEmpty() && a != null) line = a.optString("message", "");
                    Bitmap[] frames = was != null && was.sprite.equals(sprite) ? was.frames : frames(app.getAssets(), sprite);
                    next = new Shown(o.optString("state", ""), line.trim(), sprite, frames);
                }
                failed = null;
            } catch (IOException e) {
                if (!String.valueOf(e.getMessage()).equals(failed)) AppLog.w("crouton: " + e.getMessage());
                failed = String.valueOf(e.getMessage());
                next = was;   // keeps showing the last one rather than disappearing at every hiccup
            }
            boolean same = was == next || was != null && next != null && was.frames == next.frames
                    && was.state.equals(next.state) && was.line.equals(next.line);
            now = next;
            if (!same) MAIN.post(changed);
        });
    }

    /** The sprite's frames; the offline one when it has none of that name. */
    private static Bitmap[] frames(AssetManager assets, String sprite) throws IOException {
        Bitmap a = frame(assets, sprite, 0);
        if (a == null) return sprite.equals("hors_ligne") ? new Bitmap[0] : frames(assets, "hors_ligne");
        Bitmap b = frame(assets, sprite, 1);
        return b == null ? new Bitmap[] {a} : new Bitmap[] {a, b};
    }

    private static Bitmap frame(AssetManager assets, String sprite, int i) throws IOException {
        try (InputStream in = assets.open("crouton/" + sprite + "_" + i + ".png")) {
            return BitmapFactory.decodeStream(in);
        } catch (java.io.FileNotFoundException e) {
            return null;
        }
    }
}
