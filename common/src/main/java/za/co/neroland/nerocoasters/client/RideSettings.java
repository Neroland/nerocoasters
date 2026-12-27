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

    private static RideSettings mine = new RideSettings();

    private final Set<Option> on = EnumSet.noneOf(Option.class);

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
        return out;
    }

    void write(Path file) throws IOException {
        Properties lines = new Properties();
        for (Option option : Option.values()) {
            lines.setProperty(option.id(), Boolean.toString(get(option)));
        }
        Files.createDirectories(file.toAbsolutePath().getParent());
        try (OutputStream out = Files.newOutputStream(file)) {
            lines.store(out, "NeroCoasters: how you like to ride");
        }
    }
}
