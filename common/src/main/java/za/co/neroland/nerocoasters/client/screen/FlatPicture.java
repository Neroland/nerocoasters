package za.co.neroland.nerocoasters.client.screen;

import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.function.ToIntFunction;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import za.co.neroland.nerocoasters.client.mesh.Paint;
import za.co.neroland.nerocoasters.client.screen.DesignerLayout.Box;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.flat.FlatPlaces;
import za.co.neroland.nerocoasters.flat.FlatProgram;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.Vec;

/** A small drawing of a flat ride from the front, going as the ride itself goes. All sizes are to one scale. */
final class FlatPicture {

    private static final int STEEL = 0xFF9AA39A;
    private static final int GUEST = 0xFFF3C79B;
    private static final int RIM = 36;
    private static final int EDGE = 4;
    /** How much darker what is behind the middle is. */
    private static final double BEHIND = 0.55;

    /** What {@link #room} counted, by kind and size. */
    private static final int[][] ROOM = new int[FlatKind.values().length * FlatKind.SIZES][];

    private final FlatProgram program;
    private final za.co.neroland.nerocoasters.flat.Flat flat;
    private final double scale;
    private final double middleX;
    private final double ground;
    private final int steel;
    private final int cars;

    /** @param steel the paint of its posts and {@code cars} that of its cabins, as in a livery */
    FlatPicture(FlatKind kind, int size, Box at, int steel, int cars) {
        this.flat = of(kind, size);
        this.program = new FlatProgram(flat, 1, 0);
        this.scale = scale(kind, at);
        this.middleX = at.x() + at.w() / 2.0;
        this.ground = at.y() + at.h() - EDGE;
        this.steel = Paint.of(steel, STEEL);
        this.cars = Paint.of(cars, Flat.LIME);
    }

    /** The ride by itself, with its guests to the south. */
    static za.co.neroland.nerocoasters.flat.Flat of(FlatKind kind, int size) {
        return new za.co.neroland.nerocoasters.flat.Flat(kind, size, new Cell(0, 0, 0), 0);
    }

    /** Blocks it needs behind and above its base, the base with them: how wide, how deep, how high. */
    static int[] room(FlatKind kind, int size) {
        int at = kind.ordinal() * FlatKind.SIZES + size;
        if (ROOM[at] == null) {
            ROOM[at] = count(of(kind, size));
        }
        return ROOM[at];
    }

    private static int[] count(za.co.neroland.nerocoasters.flat.Flat flat) {
        List<Cell> cells = new ArrayList<>(flat.swept());
        cells.addAll(flat.frame());
        cells.add(flat.base());
        return new int[] {span(cells, Cell::x), span(cells, Cell::z), span(cells, Cell::y)};
    }

    private static int span(List<Cell> cells, ToIntFunction<Cell> axis) {
        IntSummaryStatistics seen = cells.stream().mapToInt(axis).summaryStatistics();
        return seen.getMax() - seen.getMin() + 1;
    }

    /** Pixels a block, so that the largest size just fits. */
    static double scale(FlatKind kind, Box at) {
        int[] room = room(kind, FlatKind.SIZES - 1);
        return Math.min((at.w() - 2.0 * EDGE) / room[0], (at.h() - 2.0 * EDGE) / room[2]);
    }

    private double x(Vec at) {
        return middleX + at.minus(flat.middle()).dot(flat.left()) * scale;
    }

    private double y(Vec at) {
        return ground - at.y() * scale;
    }

    private boolean behind(Vec at) {
        return at.minus(flat.middle()).dot(flat.ahead()) < -0.1;
    }

    private void line(GuiGraphicsExtractor graphics, Vec from, Vec to, int thick, int color) {
        Flat.line(graphics, x(from), y(from), x(to), y(to), thick, color);
    }

    /** A box of {@code wide} x {@code high} blocks whose middle is at {@code at}, never too small to see. */
    private void block(GuiGraphicsExtractor graphics, Vec at, double wide, double high, int color) {
        int w = Math.max(3, (int) Math.round(wide * scale));
        int h = Math.max(2, (int) Math.round(high * scale));
        int left = (int) Math.round(x(at) - w / 2.0);
        int top = (int) Math.round(y(at) - h / 2.0);
        graphics.fill(left, top, left + w, top + h, color);
    }

    /** Draws it {@code seconds} after some start; the box around it is drawn already. */
    void draw(GuiGraphicsExtractor graphics, Box at, double seconds) {
        double t = seconds % program.seconds();
        graphics.fill(at.x() + 2, (int) ground, at.x() + at.w() - 2, (int) ground + 1, Flat.DIM);
        // Two blocks tall, to show how big the ride is.
        int guest = Math.max(2, (int) Math.round(1.8 * scale));
        graphics.fill(at.x() + EDGE, (int) ground - guest, at.x() + EDGE + Math.max(1, guest / 3), (int) ground, GUEST);
        cabins(graphics, t, true);
        frame(graphics, t);
        cabins(graphics, t, false);
    }

    private void frame(GuiGraphicsExtractor graphics, double t) {
        for (Support post : flat.supports()) {
            line(graphics, new Vec(post.x(), post.bottom(), post.z()), new Vec(post.toX(), post.top(), post.toZ()), 2, steel);
        }
        Vec hub = flat.middle().plus(Vec.UP.times(flat.height()));
        switch (flat.kind()) {
            case SKY_WHEEL -> {
                Vec before = rim(hub, 0);
                for (int i = 1; i <= RIM; i++) {
                    Vec next = rim(hub, 2 * Math.PI * i / RIM);
                    line(graphics, before, next, 1, steel);
                    before = next;
                }
                for (int cabin = 0; cabin < flat.cabins(); cabin++) {
                    line(graphics, hub, new FlatPlaces(program, cabin).position(t), 1, Paint.shade(steel, BEHIND));
                }
                block(graphics, hub, 1.2, 1.2, cars);
            }
            case CAROUSEL -> {
                double wide = 2 * flat.reach() + 1;
                block(graphics, flat.middle().plus(Vec.UP.times(0.4)), wide, 0.5, Paint.shade(steel, BEHIND));
                for (int step = 0; step < 4; step++) {
                    block(graphics, hub.plus(Vec.UP.times(step * 0.5)), wide * (4 - step) / 4, 0.5,
                            step % 2 == 0 ? cars : Flat.TEXT);
                }
            }
            case STAR_FLYER -> {
                double high = new FlatPlaces(program, 0).hub(t);
                block(graphics, flat.middle().plus(Vec.UP.times(high)), 2 * flat.reach(), 0.8, cars);
                block(graphics, hub.plus(Vec.UP), 1.4, 1.4, cars);
            }
            case DROP_TOWER -> {
                for (double rung = 2; rung < flat.height(); rung += 4) {
                    block(graphics, flat.middle().plus(Vec.UP.times(rung)), 2, 0.4, Paint.shade(steel, BEHIND));
                }
                block(graphics, hub.plus(Vec.UP), 3, 1.2, cars);
            }
        }
    }

    private Vec rim(Vec hub, double a) {
        return hub.plus(flat.left().times(Math.sin(a) * flat.reach())).plus(Vec.UP.times(Math.cos(a) * flat.reach()));
    }

    /** The cabins behind the middle, or those in front of it. */
    private void cabins(GuiGraphicsExtractor graphics, double t, boolean behind) {
        for (int cabin = 0; cabin < flat.cabins(); cabin++) {
            FlatPlaces places = new FlatPlaces(program, cabin);
            Vec at = places.position(t);
            if (behind(at) != behind) {
                continue;
            }
            int color = behind ? Paint.shade(cars, BEHIND) : cars;
            switch (flat.kind()) {
                case SKY_WHEEL -> block(graphics, at.minus(Vec.UP.times(1.1)), 1.8, 1.7, color);
                case DROP_TOWER -> block(graphics, at, 2.2, 1.6, color);
                case STAR_FLYER -> {
                    line(graphics, places.hook(t), at, 1, Paint.shade(steel, behind ? BEHIND : 1));
                    block(graphics, at, 1.2, 1, color);
                }
                case CAROUSEL -> {
                    Vec horse = at.plus(Vec.UP.times(places.lift(t, 0)));
                    line(graphics, new Vec(at.x(), 0.5, at.z()), new Vec(at.x(), flat.height(), at.z()), 1,
                            Paint.shade(steel, BEHIND));
                    block(graphics, horse, 1.1, 0.8, behind ? Flat.SUBTLE : Flat.TEXT);
                }
            }
        }
    }
}
