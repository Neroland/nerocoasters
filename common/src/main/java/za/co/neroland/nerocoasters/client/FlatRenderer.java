package za.co.neroland.nerocoasters.client;

import java.util.List;

import org.joml.Quaternionf;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.client.RideRenderer.Draw;
import za.co.neroland.nerocoasters.client.mesh.CarLook;
import za.co.neroland.nerocoasters.client.mesh.FlatLook;
import za.co.neroland.nerocoasters.client.mesh.Mesh;
import za.co.neroland.nerocoasters.client.mesh.ViewCone;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.flat.FlatPlaces;
import za.co.neroland.nerocoasters.flat.FlatProgram;
import za.co.neroland.nerocoasters.track.Vec;

/** Draws the rides without a track, all but their posts: what turns or rises, the cabins, and the lights on them. */
final class FlatRenderer {

    /** Nearer than this, in blocks, the parts are drawn with everything on them. */
    private static final double FINE = 60;
    private static final double FINE_CABIN = 40;
    private static final double HALOS = 160;
    /** Ticks between two steps of the lights; each lamp is on for two steps and off for two. */
    static final int STEP = 8;
    private static final long DAY = 24000;
    private static final long DUSK = 1500;
    private static final int BLINK = 12;
    /** Block light around the lamps of a ride that has power. */
    private static final int GLOW = 12;
    /** The doors of a gondola are open this far from the bottom, in blocks along the rim, and shut a little further. */
    private static final double DOORWAY = 2.8;
    private static final double SHUTTING = 0.9;
    private static final double DOOR = 80;

    /** What one ride is drawn with this frame. */
    private record Scene(ClientLevel level, Vec3 camera, ViewCone cone, List<Draw> solid, List<Draw> glow, boolean lit,
            float shine) {

        /** The light at a place, with that of the ride's own lamps, and full light. */
        int[] light(Vec at) {
            int here = RideRenderer.light(level, at);
            int lamps = lit ? GLOW << 4 : 0;
            return new int[] {here & 0xFFFF0000 | Math.max(here & 0xFFFF, lamps), RideRenderer.BRIGHT[0]};
        }

        boolean sees(Vec at, double radius) {
            return cone.sees(at.x(), at.y(), at.z(), radius);
        }
    }

    private FlatRenderer() {
    }

    /** How clearly the shine of a lamp is seen: faint in the sun, full at night and where no sky is. */
    static float shine(long time, int sky) {
        long now = Math.floorMod(time + DUSK, DAY);
        // From dawn on, and until dusk is over.
        double sun = Math.max(0, Math.min(1, Math.min(now / (double) DUSK, (12000 + 2.0 * DUSK - now) / DUSK)));
        return (float) (1 - 0.65 * sun * sky / 15);
    }

    private static long time(ClientLevel level) {
        //? if >=26.1 {
        return level.getOverworldClockTime();
        //?} else {
        /*return level.getDayTime();
        *///?}
    }

    /** Whether the lamps of {@code group} are on at this tick. */
    static boolean on(int group, int ticks, boolean steady) {
        return steady || Math.floorMod(group - ticks / STEP, FlatLook.GROUPS) < 2;
    }

    static void draw(ClientRide ride, ClientLevel level, Vec3 camera, ViewCone cone, float partial, int ticks,
            List<Draw> solid, List<Draw> glow) {
        ClientFlat now = ride.flat();
        FlatLook look = ride.look();
        if (now == null || look == null || !ride.whole()) {
            return;
        }
        Flat flat = now.flat();
        int sky = RideRenderer.light(level, flat.middle().plus(Vec.UP.times(flat.height()))) >> 20 & 15;
        Scene scene = new Scene(level, camera, cone, solid, glow, now.powered(), shine(time(level), sky));
        FlatProgram program = now.program();
        double t = now.time(partial);
        Vec middle = flat.middle();
        Vec foot = RideRenderer.from(middle, camera);
        double height = flat.height();
        Quaternionf frame = RideView.frame(flat.ahead(), Vec.UP);
        double away = foot.plus(Vec.UP.times(Math.max(0, Math.min(height, -foot.y())))).length() - flat.reach();
        boolean fine = away < FINE;
        boolean steady = RideSettings.on(RideSettings.Option.REDUCED_EFFECTS);
        boolean moves = now.rate() > 0;

        Quaternionf turn = new Quaternionf(frame);
        Vec hub = foot;
        float turned = (float) -Math.toRadians(program.turned(t));
        switch (flat.kind()) {
            case SKY_WHEEL -> {
                hub = foot.plus(Vec.UP.times(height));
                turn.rotateZ(turned);
            }
            case DROP_TOWER -> hub = foot.plus(Vec.UP.times(program.height(t)));
            case STAR_FLYER -> {
                hub = foot.plus(Vec.UP.times(now.places(0).hub(t)));
                turn.rotateY(turned);
            }
            default -> turn.rotateY(turned);
        }
        boolean mast = flat.kind() == FlatKind.DROP_TOWER;
        if (scene.sees(foot, look.fixed().reach())) {
            int[] light = scene.light(middle.plus(Vec.UP.times(height * 0.6)));
            solid.add(new Draw(look.fixed().look(fine), foot, frame, light, 1));
            top(scene, look, foot, frame, ticks, steady, light);
        }
        if (scene.sees(hub, look.moving().reach())) {
            Vec lit = hub.minus(foot).plus(middle).plus(Vec.UP.times(flat.kind() == FlatKind.CAROUSEL ? 2 : 0.5));
            solid.add(new Draw(look.moving().look(fine), hub, turn, scene.light(lit), 1));
        }
        bulbs(scene, look, mast ? foot : hub, mast ? frame : turn, fine, away < HALOS, ticks, steady || !moves);
        for (int i = 0; i < flat.cabins(); i++) {
            cabin(scene, look, now, now.places(i), t, partial);
        }
    }

    /** A light on top that goes on and off slowly. */
    private static void top(Scene scene, FlatLook look, Vec foot, Quaternionf frame, int ticks, boolean steady, int[] light) {
        boolean blinks = look.top() != null;
        boolean on = scene.lit && (!blinks || steady || ticks / BLINK % 2 == 0);
        if (blinks) {
            scene.solid.add(new Draw(look.top(), foot, frame, on ? light : dark(light), 1));
        }
        if (on && look.topHalo() != null) {
            scene.glow.add(new Draw(look.topHalo(), foot, frame, RideRenderer.BRIGHT, scene.shine));
        }
    }

    /** What shines by itself takes the light it stands in too. */
    private static int[] dark(int[] light) {
        return new int[] {light[0]};
    }

    private static void bulbs(Scene scene, FlatLook look, Vec at, Quaternionf turn, boolean fine, boolean halos, int ticks,
            boolean steady) {
        if (!scene.sees(at, look.bulbs(0).reach())) {
            return;
        }
        int[] off = null;
        for (int group = 0; group < FlatLook.GROUPS; group++) {
            boolean on = scene.lit && on(group, ticks, steady);
            if (!on && off == null) {
                off = dark(scene.light(at.plus(new Vec(scene.camera.x, scene.camera.y + 1, scene.camera.z))));
            }
            scene.solid.add(new Draw(look.bulbs(group).look(fine), at, turn, on ? RideRenderer.BRIGHT : off, 1));
            if (on && halos) {
                scene.glow.add(new Draw(look.halo(group), at, turn, RideRenderer.BRIGHT, scene.shine));
            }
        }
    }

    private static void cabin(Scene scene, FlatLook look, ClientFlat now, FlatPlaces places, double t, float partial) {
        Vec at = RideRenderer.from(places.position(t), scene.camera);
        FlatLook.Part part = look.cabin(places.cabin());
        boolean mounts = now.flat().kind() == FlatKind.CAROUSEL;
        if (!scene.sees(at, part.reach() + (mounts ? 1.2 : 0))) {
            return;
        }
        boolean fine = at.length() < FINE_CABIN;
        Quaternionf turn = RideView.frame(places.along(t), places.up(t));
        int[] light = scene.light(places.position(t));
        if (mounts) {
            for (int seat = 0; seat < places.seats(); seat++) {
                scene.solid.add(new Draw(look.mount(places.cabin(), seat).look(fine), RideRenderer.from(places.hip(t, seat), scene.camera),
                        turn, light, 1));
            }
            return;
        }
        scene.solid.add(new Draw(part.look(fine), at, turn, light, 1));
        if (at.length() > FINE) {
            return;
        }
        CarLook.Bars bars = look.bars();
        if (bars != null) {
            Quaternionf bar = new Quaternionf(turn).rotateX((float) Math.toRadians(bars.open() * (1 - now.bars(partial))));
            scene.solid.add(new Draw(bars.mesh(), at.plus(RideRenderer.turned(turn, bars.pivot())), bar, light, 1));
        }
        Mesh door = look.door(places.cabin());
        if (door != null) {
            float open = (float) -Math.toRadians(DOOR * open(places.angle(t), now.flat().reach()));
            for (int side = 0; side < 2; side++) {
                Quaternionf way = side == 0 ? turn : new Quaternionf(turn).rotateY((float) Math.PI);
                scene.solid.add(new Draw(door, at.plus(RideRenderer.turned(way, FlatLook.hinge())),
                        new Quaternionf(way).rotateY(open), light, 1));
            }
        }
    }

    /** How far the doors of a gondola are open that is {@code angle} degrees from the bottom, from 0 to 1. */
    static double open(double angle, double reach) {
        double off = Math.abs(Math.toRadians(Math.IEEEremainder(angle, 360))) * reach;
        double share = Math.max(0, Math.min(1, (DOORWAY - off) / SHUTTING));
        return share * share * (3 - 2 * share);
    }
}
