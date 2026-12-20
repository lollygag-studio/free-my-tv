package io.freemytv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * What a Home Assistant media player plays (home_assistant_media: music on a soundbar, which the TV's own media sessions
 * never see), for Now Playing. NowPlaying.Watch reads it every POLL_MS while its screen shows, and only while Home
 * Assistant is on (HomeAssistant.on): the same server and token as the drawer's buttons, nothing else asked of it.
 */
final class HomeMedia {
    private HomeMedia() {}

    static final long POLL_MS = 10_000;
    /** The cover's side once decoded (px): enough for the screensaver's card, small in memory. */
    private static final int ART_PX = 256, ART_MAX_BYTES = 4 << 20;
    private static final String ENTITY = Config.HA_MEDIA.trim().toLowerCase(Locale.ROOT);
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "home-media");
        t.setDaemon(true);
        return t;
    });
    private static volatile String failed;   // the last error logged, so a server that's down isn't logged every round

    /** Built with a Home Assistant server and a media player's id. */
    static boolean offered() {
        return HomeAssistant.offered() && ENTITY.matches("media_player\\.[a-z0-9_]+");
    }

    interface Result {
        /**
         * text "Title · Artist · Player" and title, both null while it isn't playing (or can't be read); picture is the
         * cover's path on the server (entity_picture), or null.
         */
        void done(String text, String title, String picture);
    }

    /** Reads the player off the main thread; `result` runs there too (the caller posts it where it wants). */
    static void read(Context c, Result result) {
        final Context app = c.getApplicationContext();
        IO.execute(() -> {
            String text = null, title = null, picture = null;
            try {
                if (HomeAssistant.on(app)) {
                    JSONObject o = HomeAssistant.state(app, ENTITY);
                    JSONObject a = o.optJSONObject("attributes");
                    if (a != null && o.optString("state").equals("playing")) {
                        title = a.optString("media_title", "").trim();
                        text = describe(title, a);
                        if (title.isEmpty()) title = text;
                        picture = a.optString("entity_picture", "").trim();
                        if (picture.isEmpty()) picture = null;
                    }
                }
                failed = null;
            } catch (IOException e) {
                if (!String.valueOf(e.getMessage()).equals(failed)) AppLog.w("home media: " + (failed = e.getMessage()));
            }
            result.done(text, title, picture);
        });
    }

    interface Art {
        void done(Bitmap art);   // null when it can't be had
    }

    /** Fetches and decodes a cover off the main thread (the same thread as read: one request at a time). */
    static void art(Context c, String picture, Art result) {
        final Context app = c.getApplicationContext();
        IO.execute(() -> {
            Bitmap art = null;
            try {
                byte[] b = HomeAssistant.picture(app, picture, ART_MAX_BYTES);
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(b, 0, b.length, o);
                o.inSampleSize = 1;
                while (Math.min(o.outWidth, o.outHeight) / (o.inSampleSize * 2) >= ART_PX) o.inSampleSize *= 2;
                o.inJustDecodeBounds = false;
                Bitmap full = BitmapFactory.decodeByteArray(b, 0, b.length, o);
                if (full != null) art = Ui.downscale(full, ART_PX, ART_PX);
            } catch (IOException e) {
                AppLog.w("home media: cover: " + e.getMessage());
            }
            result.done(art);
        });
    }

    /** "Title · Artist · Player", from the parts Home Assistant gives; null when it gives none. */
    static String describe(String title, JSONObject a) {
        List<String> parts = new ArrayList<>();
        String artist = a.optString("media_artist", "").trim();
        String player = a.optString("friendly_name", "").trim();
        if (!title.isEmpty()) parts.add(title);
        if (!artist.isEmpty() && !parts.contains(artist)) parts.add(artist);
        if (!player.isEmpty() && !parts.contains(player)) parts.add(player);
        return parts.isEmpty() ? null : String.join(" · ", parts);
    }
}
