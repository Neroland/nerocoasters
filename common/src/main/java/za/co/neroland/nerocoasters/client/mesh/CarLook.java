package za.co.neroland.nerocoasters.client.mesh;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Family.Seat;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * What the cars of one livery look like, in parts: what stays in line with the track, what turns freely, and what
 * opens. Built once and kept. The meshes take two light samples: where the car is, and full brightness.
 */
public final class CarLook {

    /** Both ends of a coupler are this far from their car's middle. */
    public static final double END = 1.2;

    private record Key(Family family, int paint) {
    }

    private static final Map<Key, CarLook> LOOKS = new ConcurrentHashMap<>();

    /**
     * The bars that hold one row, in their closed place.
     *
     * @param pivot what they turn about, in the frame of the seats: x to the right, y up, ahead along minus z
     * @param back  whether the row looks backwards
     * @param open  degrees they are turned about the row's right when they are open
     */
    public record Bars(Mesh mesh, Vec pivot, boolean back, double open) {
    }

    private final Mesh first;
    private final Mesh other;
    private final @Nullable Mesh tub;
    private final List<Bars> bars;
    private final Mesh coupler = CarMesh.coupler();
    private final double couplerUp;

    private CarLook(Family family, int paint) {
        int colour = Paint.of(paint, CarMesh.own(family));
        first = CarMesh.body(family, colour, true);
        other = CarMesh.body(family, colour, false);
        tub = family.spins() ? CarMesh.tub(family, colour) : null;
        bars = bars(family, colour);
        couplerUp = family.hangs() ? -0.35 : family == Family.SINGLE_RAIL ? 0.17 : 0.1;
    }

    public static CarLook of(Livery livery) {
        return LOOKS.computeIfAbsent(new Key(livery.family(), livery.cars()), key -> new CarLook(key.family, key.paint));
    }

    /** What stays in line with the track; the first car has a nose. */
    public Mesh body(boolean leads) {
        return leads ? first : other;
    }

    /** What turns freely about the car's up, with the seats and their bars; null if nothing does. */
    public @Nullable Mesh tub() {
        return tub;
    }

    public List<Bars> bars() {
        return bars;
    }

    /** One block of coupler, forwards from where it starts. */
    public Mesh coupler() {
        return coupler;
    }

    /** How high the couplers are. */
    public double couplerUp() {
        return couplerUp;
    }

    /** One mesh for each row: the seats that are equally far ahead. */
    private static List<Bars> bars(Family family, int colour) {
        List<Bars> out = new ArrayList<>();
        List<Seat> seats = family.seats();
        for (int i = 0; i < seats.size();) {
            Seat seat = seats.get(i);
            List<Double> riders = new ArrayList<>();
            while (i < seats.size() && seats.get(i).ahead() == seat.ahead()) {
                riders.add(-seats.get(i).aside());
                i++;
            }
            boolean back = seat.turn() != 0;
            if (family.hangs() || family == Family.WING) {
                out.add(new Bars(CarMesh.shoulderBars(riders, colour), CarKit.place(0, seat.up() + 0.93, seat.ahead() - 0.2),
                        back, 68));
            } else {
                int grip = switch (family) {
                    case MINE_TRAIN, TIMBER -> 0xFFE3B341;
                    case SPINNER -> 0xFFF2C832;
                    case SINGLE_RAIL -> 0xFFF08A24;
                    case MAG -> 0xFF8CFFEA;
                    default -> CarKit.LIME;
                };
                double half = riders.size() > 1 ? 0.7 : 0.29;
                double ahead = seat.ahead() + (back ? -0.55 : 0.55);
                out.add(new Bars(CarMesh.lapBar(half, grip), CarKit.place(0, seat.up() - 0.27, ahead), back, -45));
            }
        }
        return List.copyOf(out);
    }
}
