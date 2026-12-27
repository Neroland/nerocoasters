package za.co.neroland.nerocoasters.client.mesh;

import java.util.BitSet;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.ride.Family.Seat;
import za.co.neroland.nerocoasters.ride.Photo;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Draws an on-ride photo from its numbers: the car with its riders on a piece of its track, as steep and as leaning as it
 * was, seen from ahead. In the frame of the car x is to the right, y up and minus z ahead. Plain Java.
 */
public final class PhotoPicture {

    public static final int LIME = 0xFFC8F02E;
    public static final int GREY = 0xFF9AA39A;

    /** Pixels drawn for each one kept, along each side. */
    private static final int FINE = 2;
    private static final double AWAY = 4.3;
    private static final double ASIDE = Math.toRadians(27);
    private static final double ABOVE = 0.36;
    private static final double WIDENESS = 1.25;
    private static final double NEAR = 0.15;
    private static final double BEHIND = 26;
    private static final double AHEAD = 8;
    private static final double NEXT_CAR = 2.7;
    private static final Vec SUN = new Vec(0.35, 0.85, -0.4).unit();
    private static final Vec FORWARD = new Vec(0, 0, -1);

    private static final double HEAD = 0.23;
    private static final double NECK = 0.62;
    private static final int TROUSERS = 0xFF3C4654;
    private static final int EYE = 0xFF1B1F19;
    /** Seen share of the rider's face from which on a real face can be put over it. */
    private static final double SEEN = 0.7;

    /**
     * The front of the rider's head, in shares of the picture.
     *
     * @param x       where its top corner on the left of the picture is
     * @param acrossX how far from there the other top corner is; {@code down} is the way to the corner below
     */
    public record Face(double x, double y, double acrossX, double acrossY, double downX, double downY) {
    }

    /** @param face null when the rider looks away or something is in front of them */
    public record Picture(int[] pixels, @Nullable Face face) {
    }

    private final int width;
    private final int height;
    private final int[] pixels;
    private final float[] depth;
    private final boolean[] rider;
    private final int @Nullable [] skin;
    private final boolean night;

    private final Vec right;
    private final Vec up;
    private final Vec along;
    private final Vec eye;
    private final Vec lookRight;
    private final Vec lookUp;
    private final Vec look;
    private final double scale;

    private final double[][] shape = new double[4][5];
    private boolean onFace;
    private int facePixels;

    private PhotoPicture(Photo photo, int width, int height, int @Nullable [] skin) {
        this.width = width;
        this.height = height;
        this.skin = skin;
        night = photo.night();
        pixels = new int[width * height];
        depth = new float[width * height];
        rider = new boolean[width * height];

        double pitch = Math.toRadians(real(photo.pitch()));
        double roll = Math.toRadians(real(photo.roll()));
        Vec level = new Vec(1, 0, 0);
        Vec steep = new Vec(0, Math.cos(pitch), Math.sin(pitch));
        along = new Vec(0, Math.sin(pitch), -Math.cos(pitch));
        up = steep.times(Math.cos(roll)).plus(level.times(Math.sin(roll)));
        right = level.times(Math.cos(roll)).minus(steep.times(Math.sin(roll)));

        // Half as steep as a drop: then the picture shows it, and still the faces. On the way up the floor would hide them.
        double steepness = pitch > 0 ? pitch : pitch / 2;
        Vec ahead = new Vec(0, Math.sin(steepness), -Math.cos(steepness));
        Vec over = new Vec(0, Math.cos(steepness), Math.sin(steepness));
        List<Seat> seats = photo.livery().family().seats();
        Vec middle = world(new Vec(0, seats.get(0).up() + 0.35, 0));
        // From the side the car leans to, else from the side of the rider.
        double aside = Math.abs(Math.sin(roll)) > 0.25 ? Math.sin(roll)
                : -Math.cos(roll) * seats.get(Math.max(0, Math.min(seats.size() - 1, photo.seat()))).aside();
        eye = middle.plus(ahead.times(Math.cos(ASIDE)).plus(level.times(Math.sin(ASIDE) * (aside < 0 ? -1 : 1)))
                .plus(up.times(ABOVE)).unit().times(AWAY));
        look = middle.minus(eye).unit();
        lookRight = look.cross(over).unit();
        lookUp = lookRight.cross(look);
        scale = height * WIDENESS;
    }

    /** A picture asked for with nonsense is still a picture. */
    private static double real(float degrees) {
        return Float.isFinite(degrees) ? degrees : 0;
    }

    /**
     * @param skin the ride texture, row by row, alpha red green blue; null draws plain colours
     * @return {@code width} times {@code height} pixels
     */
    public static Picture draw(Photo photo, int width, int height, int @Nullable [] skin) {
        PhotoPicture fine = new PhotoPicture(photo, width * FINE, height * FINE, skin);
        fine.sky();
        fine.track(photo);
        fine.car(photo);
        return new Picture(fine.smaller(), fine.face(photo));
    }

    private Vec world(Vec car) {
        return right.times(car.x()).plus(up.times(car.y())).minus(along.times(car.z()));
    }

    // Behind the ride.

    private void sky() {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Vec way = look.times(scale).plus(lookRight.times(x - width / 2.0)).plus(lookUp.times(height / 2.0 - y)).unit();
                pixels[y * width + x] = behind(way);
            }
        }
    }

    private int behind(Vec way) {
        double high = way.y();
        if (high < 0) {
            double near = Math.min(1, -high * 3);
            return night ? mix(0xFF1C2433, 0xFF0B120C, near) : mix(0xFFB9D3B4, 0xFF4C7A3A, near);
        }
        if (!night) {
            return mix(0xFFD7EAF7, 0xFF4C8FD9, Math.min(1, high * 1.8));
        }
        int dark = mix(0xFF26304A, 0xFF070A14, Math.min(1, high * 2));
        long cell = Math.floorDiv((long) (Math.atan2(way.x(), way.z()) * 4000), 28L) * 73856093L
                ^ Math.floorDiv((long) (high * 4000), 28L) * 19349663L;
        cell = (cell ^ cell >>> 13) * 0x5DEECE66DL;
        return Math.floorMod(cell >>> 16, 90) == 0 ? mix(dark, 0xFFFFFFFF, 0.75) : dark;
    }

    // The ride.

    private void track(Photo photo) {
        double length = AHEAD + BEHIND;
        // A path that runs towards south has its right in the west.
        TrackPath path = TrackShape.of(List.of(TrackNode.steered(Vec.ZERO, 0, 0, Section.TRACK),
                TrackNode.steered(new Vec(0, 0, length), 0, 0, Section.TRACK)), false);
        Vec base = path.position(BEHIND);
        TrackMesh.Built built = TrackMesh.build(path, new BitSet(), 0, path.length(), TrackMesh.Detail.NEAR, base,
                TrackMesh.Style.standing(photo.livery()));
        Vec back = right.times(-1);
        Vec ahead = along.times(-1);
        paint(built.track(), Vec.ZERO, back, ahead, false);
        paint(built.glow(), Vec.ZERO, back, ahead, true);
    }

    private void car(Photo photo) {
        CarLook look = CarLook.of(photo.livery());
        for (int car = 0; car < 2; car++) {
            Vec at = along.times(-NEXT_CAR * car);
            paint(look.body(car == 0 && photo.car() == 0), at, right, along.times(-1), false);
            if (look.tub() != null) {
                paint(look.tub(), at, right, along.times(-1), false);
            }
            for (CarLook.Bars bars : look.bars()) {
                int way = bars.back() ? -1 : 1;
                paint(bars.mesh(), at.plus(world(bars.pivot())), right.times(way), along.times(-way), false);
            }
        }
        List<Seat> seats = photo.livery().family().seats();
        for (int i = 0; i < seats.size(); i++) {
            if (i == photo.seat() || (photo.taken() >> i & 1) != 0) {
                boolean mine = i == photo.seat();
                paint(figure(seats.get(i), mine ? LIME : GREY, (photo.arms() >> i & 1) != 0), Vec.ZERO, right,
                        along.times(-1), false);
                if (mine) {
                    onFace = true;
                    paint(front(seats.get(i)), Vec.ZERO, right, along.times(-1), false);
                    onFace = false;
                }
            }
        }
    }

    private static Vec facing(Seat seat) {
        return FORWARD.turned(Vec.UP, Math.toRadians(seat.turn()));
    }

    private static Vec hip(Seat seat) {
        return new Vec(-seat.aside(), seat.up(), -seat.ahead());
    }

    /** Somebody who sits: a body, a head without its front, legs and arms. */
    private static Mesh figure(Seat seat, int colour, boolean armsUp) {
        Mesh mesh = new Mesh();
        Vec ahead = facing(seat);
        Vec side = ahead.cross(Vec.UP);
        Vec at = hip(seat);
        int shirt = Paint.shade(colour, 0.8);
        block(mesh, at, side, ahead, new Vec(-0.21, -0.08, -0.12), new Vec(0.21, NECK - 0.02, 0.1), shirt);
        block(mesh, at, side, ahead, new Vec(-HEAD, NECK, -HEAD), new Vec(HEAD, NECK + 2 * HEAD, HEAD - 0.01), colour);
        for (int way = -1; way <= 1; way += 2) {
            double leg = way * 0.11;
            block(mesh, at, side, ahead, new Vec(leg - 0.09, -0.12, 0), new Vec(leg + 0.09, 0.07, 0.5), TROUSERS);
            block(mesh, at, side, ahead, new Vec(leg - 0.09, -0.5, 0.34), new Vec(leg + 0.09, -0.12, 0.5), TROUSERS);
            double arm = way * 0.29;
            if (armsUp) {
                block(mesh, at, side, ahead, new Vec(arm - 0.07, 0.42, -0.07), new Vec(arm + 0.07, 1.22, 0.07), shirt);
            } else {
                block(mesh, at, side, ahead, new Vec(arm - 0.07, 0.3, -0.07), new Vec(arm + 0.07, 0.56, 0.07), shirt);
                block(mesh, at, side, ahead, new Vec(arm - 0.07, 0.16, -0.07), new Vec(arm + 0.07, 0.3, 0.4), shirt);
            }
        }
        if (colour != LIME) {
            front(mesh, seat, colour);
        }
        return mesh.trim();
    }

    private static Mesh front(Seat seat) {
        Mesh mesh = new Mesh();
        front(mesh, seat, LIME);
        return mesh.trim();
    }

    /** The front of a head: two eyes. */
    private static void front(Mesh mesh, Seat seat, int colour) {
        Vec ahead = facing(seat);
        Vec side = ahead.cross(Vec.UP);
        Vec at = hip(seat).plus(Vec.UP.times(NECK + HEAD)).plus(ahead.times(HEAD));
        plate(mesh, at, side, ahead, -HEAD, -HEAD, HEAD, HEAD, colour);
        for (int way = -1; way <= 1; way += 2) {
            plate(mesh, at.plus(ahead.times(0.004)), side, ahead, way * 0.115 - 0.035, -0.03, way * 0.115 + 0.035, 0.05, EYE);
        }
    }

    private static void plate(Mesh mesh, Vec at, Vec side, Vec normal, double x, double y, double toX, double toY, int colour) {
        mesh.quad(at.plus(side.times(x)).plus(Vec.UP.times(toY)), at.plus(side.times(toX)).plus(Vec.UP.times(toY)),
                at.plus(side.times(toX)).plus(Vec.UP.times(y)), at.plus(side.times(x)).plus(Vec.UP.times(y)), normal, -1, -1,
                -1, -1, colour);
    }

    private static void block(Mesh mesh, Vec at, Vec side, Vec ahead, Vec low, Vec high, int colour) {
        Vec[] axes = {side, Vec.UP, ahead};
        double[] from = {low.x(), low.y(), low.z()};
        double[] to = {high.x(), high.y(), high.z()};
        for (int axis = 0; axis < 3; axis++) {
            int u = (axis + 1) % 3;
            int v = (axis + 2) % 3;
            for (int end = 0; end < 2; end++) {
                Vec corner = at.plus(axes[axis].times(end == 0 ? from[axis] : to[axis]));
                Vec a = corner.plus(axes[u].times(from[u]));
                Vec b = corner.plus(axes[u].times(to[u]));
                // No place in the texture: a plain colour.
                mesh.quad(a.plus(axes[v].times(from[v])), b.plus(axes[v].times(from[v])), b.plus(axes[v].times(to[v])),
                        a.plus(axes[v].times(to[v])), axes[axis].times(end == 0 ? -1 : 1), -1, -1, -1, -1, colour);
            }
        }
    }

    // Onto the picture.

    /** Paints {@code mesh} from {@code at}, with its x and z along these directions and its y along the car's up. */
    private void paint(Mesh mesh, Vec at, Vec meshX, Vec meshZ, boolean glows) {
        float[] f = mesh.floats();
        int[] ints = mesh.ints();
        for (int quad = 0; quad + 3 < mesh.count(); quad += 4) {
            int n = quad * Mesh.FLOATS;
            Vec normal = meshX.times(f[n + 5]).plus(up.times(f[n + 6])).plus(meshZ.times(f[n + 7]));
            for (int i = 0; i < 4; i++) {
                int o = (quad + i) * Mesh.FLOATS;
                Vec place = at.plus(meshX.times(f[o])).plus(up.times(f[o + 1])).plus(meshZ.times(f[o + 2])).minus(eye);
                shape[i][0] = place.dot(lookRight);
                shape[i][1] = place.dot(lookUp);
                shape[i][2] = place.dot(look);
                shape[i][3] = f[o + 3];
                shape[i][4] = f[o + 4];
            }
            int colour = Paint.shade(ints[quad * Mesh.INTS], glows ? 1 : light(normal));
            cut(shape, colour);
        }
    }

    /** By day the sun and the sky, by night the flash of the camera. */
    private double light(Vec normal) {
        if (night) {
            return 0.28 + 0.72 * Math.max(0, -normal.dot(look));
        }
        return 0.6 + 0.15 * normal.y() + 0.35 * Math.max(0, normal.dot(SUN));
    }

    /** Leaves out what is behind the camera, then fills the rest. */
    private void cut(double[][] quad, int colour) {
        double[][] out = new double[5][];
        int count = 0;
        for (int i = 0; i < 4; i++) {
            double[] a = quad[i];
            double[] b = quad[(i + 1) % 4];
            if (a[2] >= NEAR && count < 5) {
                out[count++] = a;
            }
            if (a[2] >= NEAR != b[2] >= NEAR && count < 5) {
                double t = (NEAR - a[2]) / (b[2] - a[2]);
                double[] between = new double[5];
                for (int k = 0; k < 5; k++) {
                    between[k] = a[k] + (b[k] - a[k]) * t;
                }
                out[count++] = between;
            }
        }
        for (int i = 2; i < count; i++) {
            fill(out[0], out[i - 1], out[i], colour);
        }
    }

    private void fill(double[] a, double[] b, double[] c, int colour) {
        double ax = width / 2.0 + a[0] / a[2] * scale;
        double ay = height / 2.0 - a[1] / a[2] * scale;
        double bx = width / 2.0 + b[0] / b[2] * scale;
        double by = height / 2.0 - b[1] / b[2] * scale;
        double cx = width / 2.0 + c[0] / c[2] * scale;
        double cy = height / 2.0 - c[1] / c[2] * scale;
        double area = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
        if (Math.abs(area) < 1.0E-9) {
            return;
        }
        int left = (int) Math.max(0, Math.floor(Math.min(ax, Math.min(bx, cx))));
        int last = (int) Math.min(width - 1, Math.ceil(Math.max(ax, Math.max(bx, cx))));
        int top = (int) Math.max(0, Math.floor(Math.min(ay, Math.min(by, cy))));
        int bottom = (int) Math.min(height - 1, Math.ceil(Math.max(ay, Math.max(by, cy))));
        for (int y = top; y <= bottom; y++) {
            for (int x = left; x <= last; x++) {
                double px = x + 0.5;
                double py = y + 0.5;
                double q = ((px - ax) * (cy - ay) - (py - ay) * (cx - ax)) / area;
                double r = ((bx - ax) * (py - ay) - (by - ay) * (px - ax)) / area;
                double p = 1 - q - r;
                if (p < 0 || q < 0 || r < 0) {
                    continue;
                }
                facePixels += onFace ? 1 : 0;
                // One over how far away it is runs evenly over the picture, and so do coordinates times that.
                double close = p / a[2] + q / b[2] + r / c[2];
                int at = y * width + x;
                if (close < depth[at]) {
                    continue;
                }
                int texel = texel((p * a[3] / a[2] + q * b[3] / b[2] + r * c[3] / c[2]) / close,
                        (p * a[4] / a[2] + q * b[4] / b[2] + r * c[4] / c[2]) / close);
                if (texel >>> 24 < 26) {
                    continue;
                }
                depth[at] = (float) close;
                pixels[at] = times(texel, colour);
                rider[at] = onFace;
            }
        }
    }

    private int texel(double u, double v) {
        if (skin == null || u < 0 || v < 0) {
            return 0xFFFFFFFF;
        }
        int x = Math.min(Skin.SIZE - 1, (int) (u * Skin.SIZE));
        int y = Math.min(Skin.SIZE - 1, (int) (v * Skin.SIZE));
        return skin[y * Skin.SIZE + x];
    }

    private @Nullable Face face(Photo photo) {
        List<Seat> seats = photo.livery().family().seats();
        if (photo.seat() < 0 || photo.seat() >= seats.size()) {
            return null;
        }
        int seen = 0;
        for (boolean here : rider) {
            seen += here ? 1 : 0;
        }
        Seat seat = seats.get(photo.seat());
        Vec ahead = facing(seat);
        // Their right is on the left of whoever looks at them.
        Vec side = ahead.cross(Vec.UP).times(HEAD);
        Vec middle = hip(seat).plus(Vec.UP.times(NECK + HEAD)).plus(ahead.times(HEAD));
        Vec high = Vec.UP.times(HEAD);
        if (seen < 9 || seen < facePixels * SEEN || world(ahead).dot(look) >= 0) {
            return null;
        }
        double[] corner = place(middle.plus(side).plus(high));
        double[] across = place(middle.minus(side).plus(high));
        double[] down = place(middle.plus(side).minus(high));
        return new Face(corner[0], corner[1], across[0] - corner[0], across[1] - corner[1], down[0] - corner[0],
                down[1] - corner[1]);
    }

    private double[] place(Vec car) {
        Vec at = world(car).minus(eye);
        double away = at.dot(look);
        return new double[] {0.5 + at.dot(lookRight) / away * scale / width, 0.5 - at.dot(lookUp) / away * scale / height};
    }

    private int[] smaller() {
        int w = width / FINE;
        int h = height / FINE;
        int[] out = new int[w * h];
        for (int i = 0; i < out.length; i++) {
            int red = 0;
            int green = 0;
            int blue = 0;
            for (int k = 0; k < FINE * FINE; k++) {
                int argb = pixels[(i / w * FINE + k / FINE) * width + i % w * FINE + k % FINE];
                red += argb >> 16 & 0xFF;
                green += argb >> 8 & 0xFF;
                blue += argb & 0xFF;
            }
            int n = FINE * FINE;
            out[i] = 0xFF000000 | red / n << 16 | green / n << 8 | blue / n;
        }
        return out;
    }

    private static int times(int a, int b) {
        return 0xFF000000 | (a >> 16 & 0xFF) * (b >> 16 & 0xFF) / 255 << 16 | (a >> 8 & 0xFF) * (b >> 8 & 0xFF) / 255 << 8
                | (a & 0xFF) * (b & 0xFF) / 255;
    }

    private static int mix(int a, int b, double share) {
        int out = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 0xFF;
            out |= (int) Math.round(from + ((b >> shift & 0xFF) - from) * share) << shift;
        }
        return out;
    }
}
