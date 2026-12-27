package za.co.neroland.nerocoasters.client.mesh;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * What a flat ride of one kind, size and paint looks like, in parts that move by themselves. Built once and kept. The
 * meshes take two light samples: where the part is, and full brightness. Slow to build, so never on the render thread.
 */
public final class FlatLook {

    /** Its lights are lit in this many groups, one after the other. */
    public static final int GROUPS = 4;
    /** So many cabins after each other differ in colour. */
    private static final int COLOURS = 6;

    private record Key(FlatKind kind, int size, FlatPaint paint) {
    }

    /** One thing, near by and far away. */
    public static final class Part {

        private final Mesh near;
        private final Mesh far;
        private final double reach;

        private Part(Function<Boolean, Mesh> build) {
            near = build.apply(true);
            far = build.apply(false);
            reach = Math.max(near.reach(), far.reach());
        }

        public Mesh look(boolean fine) {
            return fine ? near : far;
        }

        /** How far it goes from where it is measured. */
        public double reach() {
            return reach;
        }
    }

    private static final Map<Key, FlatLook> LOOKS = new ConcurrentHashMap<>();

    private final Part fixed;
    private final Part moving;
    private final Part[] cabins;
    private final Mesh[] doors;
    private final CarLook.@Nullable Bars bars;
    private final Part[] bulbs = new Part[GROUPS];
    private final Mesh[] halos = new Mesh[GROUPS];
    private final @Nullable Mesh top;
    private final @Nullable Mesh topHalo;

    private FlatLook(FlatKind kind, int size, FlatPaint paint) {
        Part[] cabin = new Part[COLOURS];
        Mesh[] door = new Mesh[0];
        switch (kind) {
            case SKY_WHEEL -> {
                WheelMesh wheel = new WheelMesh(size, paint);
                fixed = new Part(wheel::fixed);
                moving = new Part(wheel::turning);
                door = new Mesh[COLOURS];
                for (int i = 0; i < COLOURS; i++) {
                    int number = i;
                    cabin[i] = new Part(fine -> wheel.gondola(number, fine));
                    door[i] = wheel.door(i);
                }
                lights((group, fine) -> wheel.bulbs(group, fine), wheel::halos);
                bars = null;
                top = null;
                topHalo = null;
            }
            case DROP_TOWER -> {
                TowerMesh tower = new TowerMesh(size, paint);
                fixed = new Part(tower::fixed);
                moving = new Part(tower::carriage);
                cabin = new Part[] {new Part(tower::row)};
                lights((group, fine) -> tower.bulbs(group, fine, false), group -> tower.bulbs(group, true, true));
                bars = tower.bars();
                top = tower.beacon();
                topHalo = tower.beaconHalo();
            }
            case STAR_FLYER -> {
                FlyerMesh flyer = new FlyerMesh(size, paint);
                fixed = new Part(flyer::fixed);
                moving = new Part(flyer::head);
                for (int i = 0; i < COLOURS; i++) {
                    int number = i;
                    cabin[i] = new Part(fine -> flyer.chair(number, fine));
                }
                lights((group, fine) -> flyer.bulbs(group, fine, false), group -> flyer.bulbs(group, true, true));
                bars = flyer.bar();
                top = null;
                topHalo = flyer.crownHalo();
            }
            default -> {
                CarouselMesh carousel = new CarouselMesh(size, paint);
                fixed = new Part(fine -> carousel.fixed());
                moving = new Part(carousel::turning);
                cabin = new Part[COLOURS * MountMesh.KINDS];
                for (int i = 0; i < cabin.length; i++) {
                    int number = i;
                    cabin[i] = new Part(fine -> MountMesh.of(number % MountMesh.KINDS, paint.cabin(number / MountMesh.KINDS), fine));
                }
                lights((group, fine) -> carousel.bulbs(group, fine, false), group -> carousel.bulbs(group, true, true));
                bars = null;
                top = null;
                topHalo = null;
            }
        }
        cabins = cabin;
        doors = door;
    }

    private interface Lights {
        Mesh build(int group, boolean fine);
    }

    private void lights(Lights build, Function<Integer, Mesh> shine) {
        for (int i = 0; i < GROUPS; i++) {
            int group = i;
            bulbs[i] = new Part(fine -> build.build(group, fine));
            halos[i] = shine.apply(i);
        }
    }

    public static FlatLook of(Flat flat, Livery livery) {
        return LOOKS.computeIfAbsent(new Key(flat.kind(), flat.size(), FlatPaint.of(livery)),
                key -> new FlatLook(key.kind, key.size, key.paint));
    }

    /** What stands still, measured from the ride's middle on the ground. */
    public Part fixed() {
        return fixed;
    }

    /** What turns or rises: from the hub of a wheel, the head of a Star Flyer, else the middle on the ground. */
    public Part moving() {
        return moving;
    }

    /** Cabin {@code number}, measured like its seats. */
    public Part cabin(int number) {
        return cabins[number % cabins.length];
    }

    /** What guest {@code seat} of a Carousel's cabin rides on, measured from their hips. */
    public Part mount(int number, int seat) {
        int kind = (number + 2 * seat) % MountMesh.KINDS;
        return cabins[(number * 2 + seat) % COLOURS * MountMesh.KINDS + kind];
    }

    /** The right door of a wheel's cabin; null where there are none. */
    public @Nullable Mesh door(int number) {
        return doors.length == 0 ? null : doors[number % doors.length];
    }

    public static Vec hinge() {
        return WheelMesh.hinge();
    }

    public CarLook.@Nullable Bars bars() {
        return bars;
    }

    /** Lights that go on and off together; they are on what moves, or up the mast of a Drop Tower. */
    public Part bulbs(int group) {
        return bulbs[group];
    }

    /** The shine round them while they are lit. */
    public Mesh halo(int group) {
        return halos[group];
    }

    /** The light on top of a Drop Tower, measured like what is fixed. */
    public @Nullable Mesh top() {
        return top;
    }

    public @Nullable Mesh topHalo() {
        return topHalo;
    }
}
