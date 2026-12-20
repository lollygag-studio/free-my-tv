package io.freemytv;

import java.util.Random;

/**
 * What Crouton feels like on the home screen, as a little Tamagotchi living in the TV: it dances when music plays,
 * says hello when you come back from an app, sleeps at night, talks about the weather, and otherwise says whatever
 * crosses its leaves. Pure logic (no Android): HomeView gives it what happens, it answers with a sprite and a line.
 * The real plant only shows through once in a while: when its sensor says it is thirsty.
 * The lines are in French on purpose: this is the house's own look, not a translated feature.
 */
final class CroutonMood {
    private CroutonMood() {}

    /** A line stays this long, unless something happens. */
    static final long LINE_MS = 150_000;

    /** What happened on the TV, as HomeView saw it. */
    static final class Scene {
        int hour;                 // 0 to 23
        String playing;           // the title playing, null when nothing plays
        long sincePlayStart = -1; // ms since that title started, -1 when nothing plays
        long sinceStop = -1;      // ms since music stopped, -1 when it didn't (or long ago)
        long sinceBack = -1;      // ms since the home screen came back after an app, -1 when not recently
        long away;                // how long that app had the screen
        double temp = Double.NaN; // outside, °C
        boolean rain;
        String realState = "";    // the plant's state sensor (the first of crouton=), "" when unknown
        String haLine = "";       // what Home Assistant's "Crouton dit" says
        String light;             // a lamp that just changed (its tile's name), null when none did
        boolean lightOn;          // whether it came on (or went off)
        long sinceLight = -1;     // ms since it changed
    }

    /** A little movement Crouton makes now and then (HomeView draws it). */
    static final int NONE = 0, LOOK = 1, HOP = 2, YAWN = 3, HEART = 4;

    /** The answer: which sprite, whether it dances, the bubble's tag and line, and a gesture to make right away. */
    static final class Mood {
        final String sprite, tag, line;
        final boolean dance;
        final int gesture;

        Mood(String sprite, boolean dance, String tag, String line) {
            this(sprite, dance, tag, line, NONE);
        }

        Mood(String sprite, boolean dance, String tag, String line, int gesture) {
            this.sprite = sprite;
            this.dance = dance;
            this.tag = tag;
            this.line = line;
            this.gesture = gesture;
        }
    }

    /** A gesture for when nothing happens: looking around, a hop, a yawn late in the evening. */
    static int idleGesture(int hour, Random random) {
        int roll = random.nextInt(10);
        if (hour >= 21 && roll < 3) return YAWN;
        return roll < 6 ? LOOK : roll < 9 ? HOP : HEART;
    }

    private static final String[] IDLE = {
        "Je fais la sieste debout, c'est mon talent.",
        "Tu savais que mes feuilles changent de couleur avec la lumière ?",
        "On regarde quoi ce soir ? Pas un docu sur les cactus, ils se la racontent.",
        "Je pousse. Lentement. Mais je pousse.",
        "Si tu t'ennuies, je connais une plante qui adore la compagnie.",
        "Mon pot me va bien, non ? C'est de la terre cuite, tout ce qu'il y a de chic.",
        "J'ai compté les points du fond d'écran. Il y en a beaucoup.",
        "Un jour, je serai un arbre. Ou pas.",
        "Photosynthèse en cours… merci de patienter.",
        "Rien à signaler côté salon. Tout est vert.",
        "Je garde la télé pendant que tu choisis.",
        "Petite pensée pour les plantes en plastique. Courage à elles.",
    };
    private static final String[] MUSIC = {
        "Ça, c'est mon morceau !",
        "Je bouge mes feuilles en rythme, regarde.",
        "Monte le son, j'ai des racines qui vibrent.",
        "Les plantes aiment la musique, c'est prouvé. Enfin, moi en tout cas.",
        "Si je pouvais claquer des doigts…",
        "Ambiance soirée dans le pot !",
    };
    private static final String[] MUSIC_START = {
        "Oh, « %s » ! J'adore.",
        "« %s »… bon choix, je danse.",
        "C'est parti pour « %s » !",
    };
    private static final String[] STOPPED = {
        "Déjà fini ? Remets-nous un son.",
        "Le silence, c'est bien aussi. Un peu.",
        "Bis ! Bis !",
    };
    private static final String[] BACK = {
        "Te revoilà ! C'était bien ?",
        "Re ! Je t'ai gardé la place.",
        "Alors, tu me racontes ?",
    };
    private static final String[] NIGHT = {
        "Zzz… je rêve de soleil.",
        "Il est tard, même la télé baille.",
        "Chut, je dors. Enfin, j'essaie.",
    };
    private static final String[] MORNING = {
        "Bonjour ! J'ai bien dormi, et toi ?",
        "Le matin, je déplie mes feuilles. Comme toi tes bras.",
        "Café pour toi, lumière pour moi ?",
    };
    private static final String[] EVENING = {
        "Soirée télé ? Je réserve le meilleur coin.",
        "Bonne soirée ! Je surveille le salon.",
    };
    private static final String[] RAIN = {
        "Il pleut dehors. Moi je préfère l'arrosoir, c'est plus précis.",
        "La pluie, ça me donne envie de pousser.",
    };
    private static final String[] COLD = {
        "Brr, il fait froid dehors. Heureusement qu'on est au chaud.",
    };
    private static final String[] LIGHT_ON = {
        "Ah, %s ! Merci pour la lumière.",
        "%s allumée, je revis !",
        "De la lumière côté %s, j'en profite.",
    };
    private static final String[] LIGHT_OFF = {
        "Oh, %s s'éteint. Je garde les yeux ouverts.",
        "Plus de lumière côté %s…",
    };
    private static final String[] THIRST = {
        "Psst… pour de vrai, j'ai soif.",
        "Petit rappel : un verre d'eau, ça me ferait plaisir.",
    };

    /**
     * The mood for this moment. `previous` is the line on screen (not said twice in a row); `random` picks among the
     * lines.
     */
    static Mood pick(Scene s, String previous, Random random) {
        if (s.playing != null) {
            if (s.sincePlayStart >= 0 && s.sincePlayStart < 60_000) {
                return new Mood("heureux", true, "Crouton · en rythme", String.format(one(MUSIC_START, previous, random), s.playing));
            }
            return new Mood("heureux", true, "Crouton · en rythme", one(MUSIC, previous, random));
        }
        if (s.light != null && s.sinceLight >= 0 && s.sinceLight < 60_000) {
            return s.lightOn ? new Mood("heureux", false, "Crouton", String.format(one(LIGHT_ON, previous, random), s.light), HEART)
                    : new Mood("heureux", false, "Crouton", String.format(one(LIGHT_OFF, previous, random), s.light), LOOK);
        }
        if (s.sinceStop >= 0 && s.sinceStop < 90_000) return new Mood("heureux", false, "Crouton", one(STOPPED, previous, random));
        if (s.sinceBack >= 0 && s.sinceBack < 60_000 && s.away > 10 * 60_000) {
            return new Mood("heureux", false, "Crouton", one(BACK, previous, random), HOP);
        }
        boolean night = s.hour < 7;
        if (night) return new Mood("dort", false, "Crouton · dodo", one(NIGHT, previous, random));
        if ("Soif".equals(s.realState) && random.nextInt(3) == 0) {
            return new Mood("soif", false, "Crouton · psst", one(THIRST, previous, random));
        }
        int roll = random.nextInt(10);
        if (s.hour < 10 && roll < 4) return new Mood("heureux", false, "Crouton", one(MORNING, previous, random));
        if (s.hour >= 19 && roll < 3) return new Mood("heureux", false, "Crouton", one(EVENING, previous, random));
        if (s.rain && roll < 5) return new Mood("heureux", false, "Crouton", one(RAIN, previous, random));
        if (s.temp < 5 && roll < 5) return new Mood("trop_froid", false, "Crouton", one(COLD, previous, random));
        if (!s.haLine.isEmpty() && roll >= 7 && !s.haLine.equals(previous)) return new Mood("heureux", false, "Crouton", s.haLine);
        return new Mood("heureux", false, "Crouton", one(IDLE, previous, random));
    }

    /** One of the lines, not the one already shown when there is another. */
    private static String one(String[] lines, String previous, Random random) {
        String line = lines[random.nextInt(lines.length)];
        if (lines.length > 1 && line.equals(previous)) line = lines[(java.util.Arrays.asList(lines).indexOf(line) + 1) % lines.length];
        return line;
    }
}
