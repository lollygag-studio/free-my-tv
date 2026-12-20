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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Crouton, the living room's croton, on the home screen and the screensaver (crouton= in config.properties, Lollygag 98
 * only): the same pixel sprites as its Home Assistant dashboard (app/assets/crouton/, two frames per state, copied by
 * maison/crouton_images.py). On the home screen it lives its own life (CroutonMood); from Home Assistant it only takes
 * the real plant's state (the first sensor) and its "Crouton dit" line (the second, after the comma), read every
 * POLL_MS through the drawer's server and token.
 */
final class Crouton {
    private Crouton() {}

    static final long POLL_MS = 60_000;
    /** A frame lasts this long, as on the dashboard's GIF... nearly: the home screen only wakes once a second at rest. */
    static final long FRAME_MS = 1000;
    static final String[] SPRITES = {"heureux", "dort", "soif", "arrose", "trop_arrose", "trop_chaud", "trop_froid", "trop_sombre", "hors_ligne"};
    private static final String[] ENTITIES = Config.CROUTON.trim().toLowerCase(Locale.ROOT).split("\\s*,\\s*");
    private static final String STATE = ENTITIES[0], LINE = ENTITIES.length > 1 ? ENTITIES[1] : "";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "crouton");
        t.setDaemon(true);
        return t;
    });
    private static final Map<String, Bitmap[]> FRAMES = new ConcurrentHashMap<>();
    private static volatile String realState = "", realSprite = "hors_ligne", haLine = "";
    private static volatile String failed;

    static boolean offered() {
        return Look.RETRO && HomeAssistant.offered() && STATE.matches("sensor\\.[a-z0-9_]+")
                && (LINE.isEmpty() || LINE.matches("sensor\\.[a-z0-9_]+"));
    }

    /** The plant's state as its sensor says it ("Soif", "Dort"…), "" until read. */
    static String realState() {
        return realState;
    }

    /** The sprite for the real state, as the sensor's "sprite" attribute names it (the screensaver shows that one). */
    static String realSprite() {
        return realSprite;
    }

    static String haLine() {
        return haLine;
    }

    /** A sprite's frames, or null while they aren't loaded (the first read loads them all). */
    static Bitmap[] frames(String sprite) {
        Bitmap[] f = FRAMES.get(sprite);
        return f != null ? f : FRAMES.get("heureux");
    }

    /** Reads the sensors off the main thread; `changed` runs on it when something changed. */
    static void read(Context c, Runnable changed) {
        final Context app = c.getApplicationContext();
        IO.execute(() -> {
            String before = realState + "\n" + realSprite + "\n" + haLine + "\n" + FRAMES.size();
            if (FRAMES.isEmpty()) load(app.getAssets());
            try {
                if (HomeAssistant.on(app)) {
                    JSONObject o = HomeAssistant.state(app, STATE);
                    JSONObject a = o.optJSONObject("attributes");
                    String sprite = a == null ? "" : a.optString("sprite", "");
                    realSprite = FRAMES.containsKey(sprite) ? sprite : "hors_ligne";
                    realState = o.optString("state", "");
                    if (!LINE.isEmpty()) haLine = HomeAssistant.state(app, LINE).optString("state", "").trim();
                }
                failed = null;
            } catch (IOException e) {
                if (!String.valueOf(e.getMessage()).equals(failed)) AppLog.w("crouton: " + e.getMessage());
                failed = String.valueOf(e.getMessage());
            }
            if (!before.equals(realState + "\n" + realSprite + "\n" + haLine + "\n" + FRAMES.size())) MAIN.post(changed);
        });
    }

    private static void load(AssetManager assets) {
        for (String sprite : SPRITES) {
            Bitmap a = frame(assets, sprite, 0), b = frame(assets, sprite, 1);
            if (a != null) FRAMES.put(sprite, b == null ? new Bitmap[] {a} : new Bitmap[] {a, b});
        }
    }

    private static Bitmap frame(AssetManager assets, String sprite, int i) {
        try (InputStream in = assets.open("crouton/" + sprite + "_" + i + ".png")) {
            return BitmapFactory.decodeStream(in);
        } catch (IOException e) {
            return null;
        }
    }
}
