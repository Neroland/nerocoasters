package za.co.neroland.nerocoasters.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import za.co.neroland.nerocoasters.track.Vec;

/** Paper flakes that are shot out, slow down, flutter to the ground and lie there for a moment. Plain Java. */
final class Confetti {

    static final int BURST = 80;
    static final int BURST_REDUCED = 24;
    /** The most flakes there are at once; more are not shot. */
    static final int MOST = 640;
    static final int COLOURS = 8;
    /** The last ticks of a flake, in which it shrinks away. */
    static final int FADES = 15;
    private static final double FALL = 0.025;
    private static final double AIR = 0.86;
    private static final double SPREAD = 0.42;

    /** Whether a flake cannot be at a place. */
    interface Ground {
        boolean solid(double x, double y, double z);
    }

    /** One flake: where it was a tick ago and is now, and how it turns. */
    static final class Flake {
        final int colour;
        final double turnX;
        final double turnY;
        private final double sway;
        private Vec before;
        private Vec at;
        private Vec way;
        private int age;
        private int left;
        private boolean lies;

        private Flake(int colour, Vec at, Vec way, int left, double turnX, double turnY, double sway) {
            this.colour = colour;
            this.before = at;
            this.at = at;
            this.way = way;
            this.left = left;
            this.turnX = turnX;
            this.turnY = turnY;
            this.sway = sway;
        }

        Vec at(double partial) {
            return before.plus(at.minus(before).times(partial));
        }

        /** How far it has turned, in ticks of turning; a flake that lies is still. */
        double turned(double partial) {
            return lies ? age : age + partial;
        }

        /** 1, and less once it goes. */
        float size(float partial) {
            return Math.max(0, Math.min(1, (left - partial) / FADES));
        }

        boolean lies() {
            return lies;
        }

        private void tick(Ground ground) {
            left--;
            before = at;
            if (lies) {
                return;
            }
            age++;
            way = way.times(AIR).plus(new Vec(0.006 * Math.sin(age * 0.3 + sway), -FALL * (1 - 0.5 * Math.abs(Math.sin(age * 0.2 + sway))),
                    0.006 * Math.cos(age * 0.27 + sway)));
            Vec next = at.plus(way);
            if (ground.solid(next.x(), next.y(), next.z())) {
                lies = way.y() < 0 && ground.solid(at.x(), next.y(), at.z());
                way = new Vec(0, Math.min(0, way.y()), 0);
            } else {
                at = next;
            }
        }
    }

    private final List<Flake> flakes = new ArrayList<>();
    private final Random random;

    Confetti(long seed) {
        random = new Random(seed);
    }

    List<Flake> flakes() {
        return flakes;
    }

    /** Shoots {@code count} flakes from {@code from} the way {@code along} points. */
    void burst(Vec from, Vec along, int count) {
        for (int i = 0; i < count && flakes.size() < MOST; i++) {
            Vec aside = new Vec(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).times(SPREAD);
            Vec way = along.plus(aside).times(0.45 + 0.65 * random.nextDouble());
            flakes.add(new Flake(random.nextInt(COLOURS), from, way, 90 + random.nextInt(60),
                    0.15 + 0.35 * random.nextDouble(), 0.1 + 0.3 * random.nextDouble(), random.nextDouble() * 6.28));
        }
    }

    void tick(Ground ground) {
        for (Flake flake : flakes) {
            flake.tick(ground);
        }
        flakes.removeIf(flake -> flake.left <= 0);
    }

    void clear() {
        flakes.clear();
    }
}
