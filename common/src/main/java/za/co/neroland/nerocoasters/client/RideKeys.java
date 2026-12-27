package za.co.neroland.nerocoasters.client;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
//? if >=1.21.9 {
import net.minecraft.resources.Identifier;
//?}

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.client.screen.SettingsScreen;
import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.network.RidePayloads;
import za.co.neroland.nerocoasters.platform.Services;

/**
 * The keys of a rider. Both start without a key: jumping does nothing in a car, so the jump key raises the arms, and a
 * second binding on Space would take it from vanilla on some loaders.
 */
public final class RideKeys {

    /** Ticks after which the server is told again when it still thinks otherwise. */
    private static final int AGAIN = 10;

    //? if >=1.21.9 {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, NeroCoastersCommon.MOD_ID));
    //?} else {
    /*private static final String CATEGORY = "key.category.nerocoasters.nerocoasters";
    *///?}
    private static final KeyMapping ARMS = key("arms");
    private static final KeyMapping SETTINGS = key("settings");

    private static boolean told;
    private static int since;

    private RideKeys() {
    }

    private static KeyMapping key(String name) {
        return new KeyMapping("key." + NeroCoastersCommon.MOD_ID + "." + name, InputConstants.UNKNOWN.getValue(), CATEGORY);
    }

    /** What a loader registers. */
    public static List<KeyMapping> all() {
        return List.of(ARMS, SETTINGS);
    }

    /** At the end of a client tick. */
    static void tick(Minecraft minecraft) {
        while (SETTINGS.consumeClick()) {
            if (minecraft.player != null && minecraft.gui.screen() == null) {
                SettingsScreen.open();
            }
        }
        if (minecraft.player == null || !(minecraft.player.getVehicle() instanceof CarEntity car)) {
            told = false;
            since = 0;
            return;
        }
        boolean up = minecraft.gui.screen() == null && (minecraft.options.keyJump.isDown() || ARMS.isDown());
        boolean known = (car.arms() >> car.seat(minecraft.player) & 1) != 0;
        since++;
        if (up != told || up != known && since >= AGAIN) {
            told = up;
            since = 0;
            Services.NETWORK.sendToServer(new RidePayloads.Arms(up));
        }
    }
}
