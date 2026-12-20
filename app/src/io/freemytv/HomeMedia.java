package io.freemytv;

import android.content.Context;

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
        /** text "Title · Artist · Player" and title, both null while it isn't playing (or can't be read). */
        void done(String text, String title);
    }

    /** Reads the player off the main thread; `result` runs there too (the caller posts it where it wants). */
    static void read(Context c, Result result) {
        final Context app = c.getApplicationContext();
        IO.execute(() -> {
            String text = null, title = null;
            try {
                if (HomeAssistant.on(app)) {
                    JSONObject o = HomeAssistant.state(app, ENTITY);
                    JSONObject a = o.optJSONObject("attributes");
                    if (a != null && o.optString("state").equals("playing")) {
                        title = a.optString("media_title", "").trim();
                        text = describe(title, a);
                        if (title.isEmpty()) title = text;
                    }
                }
                failed = null;
            } catch (IOException e) {
                if (!String.valueOf(e.getMessage()).equals(failed)) AppLog.w("home media: " + (failed = e.getMessage()));
            }
            result.done(text, title);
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
