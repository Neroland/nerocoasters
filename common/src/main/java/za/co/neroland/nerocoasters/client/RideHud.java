package za.co.neroland.nerocoasters.client;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerolandcore.client.notify.NeroNotifications;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.client.mesh.SeatColour;
import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.flat.FlatPlaces;
import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.track.TrackPath;

/**
 * The panel of somebody who is on a ride: speed, G-force, height and airtime, in the corner of Core's notices, which
 * stack below it. Each loader draws it as one layer of its HUD.
 */
public final class RideHud {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, "ride_hud");

    private static final int MARGIN = 4;
    private static final int WIDTH = 118;
    private static final int LINE = 11;
    private static final int HEIGHT = 7 + 4 * LINE;
    private static final int INSET = 7;
    /** Below the icons of potion effects in the top right corner. */
    private static final int BELOW_EFFECTS = 52;
    private static final int PANEL = 0xD0181C18;
    private static final int EDGE = 0xFF3A4138;
    private static final int LIME = 0xFFC8F02E;
    private static final int TEXT = 0xFFF1F4EA;
    private static final int SUBTLE = 0xFFA3AB9B;

    private static @Nullable CarEntity car;
    private static RideNumbers numbers = new RideNumbers();
    /** Whether there is anything to show: the player sits in a car on a track, or in the cabin of a ride. */
    private static boolean riding;
    private static volatile int bottom;
    private static NeroNotifications.@Nullable Corner reserved;

    private RideHud() {
    }

    /** At the end of a client tick. */
    static void tick(Minecraft minecraft) {
        CarEntity now = minecraft.player != null && minecraft.player.getVehicle() instanceof CarEntity mine ? mine : null;
        if (now != car) {
            car = now;
            numbers = new RideNumbers();
        }
        ClientRide ride = now == null ? null : ClientRides.ride(now.ride());
        ClientTrain train = ride == null ? null : ride.train(now.train());
        TrackPath path = now == null ? null : now.track();
        riding = train != null && path != null;
        if (riding) {
            numbers.tick(path, now.at(), train.speed(), ride.sync().gravity() * RideForces.EARTH);
        } else if (now != null && now.places() instanceof FlatPlaces cabin) {
            ClientFlat flat = ride == null ? null : ride.flat();
            riding = flat != null;
            if (riding) {
                numbers.tick(cabin, now.at(), now.seat(minecraft.player), flat.rate(), ride.sync().gravity() * RideForces.EARTH);
            }
        }
    }

    /** How much wider than usual the local player's view is. */
    public static float wider() {
        return riding && RideSettings.on(RideSettings.Option.SPEED_VIEW) ? RideNumbers.wider(numbers.speed()) : 1;
    }

    public static void render(GuiGraphicsExtractor graphics) {
        BoardingHud.render(graphics);
        Minecraft minecraft = Minecraft.getInstance();
        NeroNotifications.Corner corner = NeroNotifications.corner();
        if (corner != reserved) {
            reserved = corner;
            NeroNotifications.reserve(ID, corner, () -> bottom);
        }
        if (!riding || minecraft.player == null || minecraft.gui.hud.isHidden()
                || !RideSettings.on(RideSettings.Option.HUD)) {
            bottom = 0;
            return;
        }
        boolean right = corner == NeroNotifications.Corner.TOP_RIGHT;
        int x = right ? graphics.guiWidth() - MARGIN - WIDTH : MARGIN;
        int y = right && !minecraft.player.getActiveEffects().isEmpty() ? BELOW_EFFECTS : MARGIN;
        bottom = y + HEIGHT;
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, EDGE);
        graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1, PANEL);
        graphics.fill(x, y, x + 2, y + HEIGHT, LIME);
        Font font = minecraft.font;
        int top = y + 5;
        line(graphics, font, "speed", RideNumbers.digits(numbers.speed()), x, top, LIME);
        line(graphics, font, "force", RideNumbers.digits(numbers.force()), x, top + LINE,
                SeatColour.of((int) Math.round(numbers.force() * 10)));
        line(graphics, font, "height", RideNumbers.digits(numbers.height()), x, top + 2 * LINE, TEXT);
        line(graphics, font, "airtime", RideNumbers.digits(numbers.airtime()), x, top + 3 * LINE, TEXT);
    }

    private static void line(GuiGraphicsExtractor graphics, Font font, String what, String value, int x, int y, int color) {
        String said = Component.translatable("nerocoasters.hud." + what + ".value", value).getString();
        graphics.text(font, Component.translatable("nerocoasters.hud." + what).getString(), x + INSET, y, SUBTLE, false);
        graphics.text(font, said, x + WIDTH - INSET + 2 - font.width(said), y, color, false);
    }
}
