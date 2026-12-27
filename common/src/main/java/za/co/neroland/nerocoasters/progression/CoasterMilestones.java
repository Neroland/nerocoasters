package za.co.neroland.nerocoasters.progression;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.telemetry.NeroCoastersTelemetry;
import za.co.neroland.nerolandcore.progression.ProgressionGates;

/**
 * NeroCoasters' record gates ({@code data/nerocoasters/neroland_gates/}): milestones of one player that a quest or a
 * trophy waits for. They are opened only here and nothing reads them to decide what a player may do. A gate says that
 * something happened, never on which ride. The player id goes only into Neroland Core's gate store.
 */
public final class CoasterMilestones {

    public static final Identifier FIRST_RIDE = gate("first_ride");
    public static final Identifier FIRST_INVERSION = gate("first_inversion");
    public static final Identifier HUNDRED_KMH = gate("hundred_kmh");
    public static final Identifier FIRST_LAUNCH = gate("first_launch");
    public static final Identifier FIRST_PHOTO = gate("first_photo");
    public static final Identifier FIRST_RIDE_BUILT = gate("first_ride_built");
    public static final Identifier CART_BUILT = gate("cart_built");
    public static final Identifier FIRST_REPAIR = gate("first_repair");
    public static final Identifier FIRST_TICKET_SOLD = gate("first_ticket_sold");
    public static final Identifier FIRST_VILLAGER_GUEST = gate("first_villager_guest");
    public static final Identifier BIG_PARK = gate("big_park");

    /** 100 km/h in blocks a second. */
    public static final double FAST = 100 / 3.6;
    /** A train whose up points further down than this is upside down. */
    public static final double UPSIDE_DOWN = -0.5;
    /** The rides that make a {@link #BIG_PARK}. */
    public static final int BIG_PARK_RIDES = 5;

    private CoasterMilestones() {
    }

    private static Identifier gate(String path) {
        return Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, path);
    }

    /** Opened by a run on a flat ride of {@code kind}. */
    public static Identifier rode(FlatKind kind) {
        return gate("rode_" + kind.id());
    }

    /** Every record gate. */
    public static List<Identifier> all() {
        List<Identifier> out = new ArrayList<>(List.of(FIRST_RIDE, FIRST_INVERSION, HUNDRED_KMH, FIRST_LAUNCH, FIRST_PHOTO,
                FIRST_RIDE_BUILT, CART_BUILT, FIRST_REPAIR, FIRST_TICKET_SOLD, FIRST_VILLAGER_GUEST, BIG_PARK));
        for (FlatKind kind : FlatKind.values()) {
            out.add(rode(kind));
        }
        return out;
    }

    /** Opens {@code gate} for {@code player}, online or not. A failure never reaches the ride. */
    public static void record(MinecraftServer server, @Nullable UUID player, Identifier gate) {
        if (player == null) {
            return;
        }
        try {
            if (!ProgressionGates.isOpen(server, player, gate)) {
                ProgressionGates.open(server, player, gate);
            }
        } catch (RuntimeException e) {
            NeroCoastersTelemetry.captureHandledException(e, "progression", "record_gate");
        }
    }
}
