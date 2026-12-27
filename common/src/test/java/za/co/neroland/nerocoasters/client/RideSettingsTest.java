package za.co.neroland.nerocoasters.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import za.co.neroland.nerocoasters.client.RideSettings.Option;

class RideSettingsTest {

    @TempDir
    Path folder;

    @Test
    void whatIsWrittenIsReadAgain() throws Exception {
        Path file = folder.resolve("config").resolve(RideSettings.FILE_NAME);
        RideSettings settings = new RideSettings();
        for (Option option : Option.values()) {
            settings.set(option, !settings.get(option));
        }
        settings.setMusic(25);
        settings.write(file);
        RideSettings read = RideSettings.read(file);
        assertEquals(25, read.getMusic());
        for (Option option : Option.values()) {
            assertEquals(settings.get(option), read.get(option), option.id());
        }
    }

    @Test
    void theMusicGetsQuieterUntilItIsOff() {
        int now = 100;
        for (int next : new int[] {75, 50, 25, 0, 100}) {
            now = RideSettings.quieter(now);
            assertEquals(next, now);
        }
    }

    @Test
    void whatIsMissingOrNonsenseStaysAsItIsAtFirst() throws Exception {
        Path file = folder.resolve(RideSettings.FILE_NAME);
        RideSettings first = new RideSettings();
        assertEquals(first.get(Option.HUD), RideSettings.read(file).get(Option.HUD));
        Files.writeString(file, "hud=maybe\nsoft_roll= TRUE \nunknown=1\nmusic=loud\n");
        RideSettings read = RideSettings.read(file);
        assertEquals(100, read.getMusic());
        assertEquals(true, read.get(Option.HUD));
        assertEquals(true, read.get(Option.SOFT_ROLL));
        assertEquals(false, read.get(Option.LEVEL_HORIZON));
    }
}
