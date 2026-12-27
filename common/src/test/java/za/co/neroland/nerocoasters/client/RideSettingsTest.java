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
        settings.write(file);
        RideSettings read = RideSettings.read(file);
        for (Option option : Option.values()) {
            assertEquals(settings.get(option), read.get(option), option.id());
        }
    }

    @Test
    void whatIsMissingOrNonsenseStaysAsItIsAtFirst() throws Exception {
        Path file = folder.resolve(RideSettings.FILE_NAME);
        RideSettings first = new RideSettings();
        assertEquals(first.get(Option.HUD), RideSettings.read(file).get(Option.HUD));
        Files.writeString(file, "hud=maybe\nsoft_roll= TRUE \nunknown=1\n");
        RideSettings read = RideSettings.read(file);
        assertEquals(true, read.get(Option.HUD));
        assertEquals(true, read.get(Option.SOFT_ROLL));
        assertEquals(false, read.get(Option.LEVEL_HORIZON));
    }
}
