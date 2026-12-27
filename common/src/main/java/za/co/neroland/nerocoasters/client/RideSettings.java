package za.co.neroland.nerocoasters.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.platform.Services;

/**
 * How this player likes to ride: only for their own screen, kept in {@code config/nerocoasters-client.properties} and
 * never sent anywhere.
 */
public final class RideSettings {

    public static final String FILE_NAME = "nerocoasters-client.properties";

    /** One switch, and whether it is on until the player says otherwise. */
    public enum Option {
        /** Speed, height and G-force on screen. */
        HUD(true),
        /** What to press at a station to get on, and when the train leaves. */
        BOARDING_HELP(true),
        /** The view turns with the train but never tilts. */
        LEVEL_HORIZON(false),
        /** Curves and banks tilt the view half as much. */
        SOFT_ROLL(false),
        /** The view gets a little wider the faster it goes. */
        SPEED_VIEW(true),
        /** Show effects are dim and do not change quickly. */
        REDUCED_EFFECTS(false);

        private final boolean first;

        Option(boolean first) {
            this.first = first;
        }

        /** What it is called in the file and in the language keys. */
        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** How loud the music of a ride is at first, and how much a step changes it, in percent. */
    private static final int LOUDEST = 100;
    private static final int STEP = 25;
    private static final String MUSIC = "music";

    private static RideSettings mine = new RideSettings();

    private final Set<Option> on = EnumSet.noneOf(Option.class);
    private int music = LOUDEST;

    RideSettings() {
        for (Option option : Option.values()) {
            set(option, option.first);
        }
    }

    /** This player's own. */
    public static boolean on(Option option) {
        return mine.get(option);
    }

    /** Switches one of this player's own settings and keeps it. */
    public static void change(Option option, boolean now) {
        mine.set(option, now);
        save();
    }

    /** How loud this player hears the music of a ride, 0 to 100. */
    public static int music() {
        return mine.music;
    }

    /** One step quieter, and from silence to the loudest. */
    public static void changeMusic() {
        mine.music = quieter(mine.music);
        save();
    }

    static int quieter(int now) {
        return now <= 0 ? LOUDEST : Math.max(0, now - STEP);
    }

    private static void save() {
        try {
            mine.write(file());
        } catch (IOException | RuntimeException e) {
            NeroCoastersCommon.LOGGER.warn("[NeroCoasters] The ride settings could not be saved");
        }
    }

    /** Once, while the client starts. */
    static void load() {
        try {
            mine = read(file());
        } catch (IOException | RuntimeException e) {
            NeroCoastersCommon.LOGGER.warn("[NeroCoasters] The ride settings could not be read; using the defaults");
        }
    }

    private static Path file() {
        return Services.PLATFORM.getConfigDir().resolve(FILE_NAME);
    }

    boolean get(Option option) {
        return on.contains(option);
    }

    void set(Option option, boolean now) {
        if (now) {
            on.add(option);
        } else {
            on.remove(option);
        }
    }

    /** What the file says; whatever is missing or not understood stays as it is at first. */
    static RideSettings read(Path file) throws IOException {
        RideSettings out = new RideSettings();
        if (!Files.isRegularFile(file)) {
            return out;
        }
        Properties lines = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            lines.load(in);
        }
        for (Option option : Option.values()) {
            String said = lines.getProperty(option.id(), "").trim();
            if (said.equalsIgnoreCase("true") || said.equalsIgnoreCase("false")) {
                out.set(option, Boolean.parseBoolean(said));
            }
        }
        try {
            out.setMusic(Integer.parseInt(lines.getProperty(MUSIC, "").trim()));
        } catch (NumberFormatException e) {
            // Missing or not a number: as loud as at first.
        }
        return out;
    }

    int getMusic() {
        return music;
    }

    void setMusic(int next) {
        music = Math.max(0, Math.min(LOUDEST, next));
    }

    void write(Path file) throws IOException {
        Properties lines = new Properties();
        for (Option option : Option.values()) {
            lines.setProperty(option.id(), Boolean.toString(get(option)));
        }
        lines.setProperty(MUSIC, Integer.toString(music));
        Files.createDirectories(file.toAbsolutePath().getParent());
        try (OutputStream out = Files.newOutputStream(file)) {
            lines.store(out, "NeroCoasters: how you like to ride");
        }
    }
}
