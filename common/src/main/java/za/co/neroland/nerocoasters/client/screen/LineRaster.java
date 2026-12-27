package za.co.neroland.nerocoasters.client.screen;

import java.util.Arrays;

import za.co.neroland.nerocoasters.client.mesh.RideLines;

/** Draws a ride as lines into a picture, nearer ones over further ones. Plain Java. */
final class LineRaster {

    static final double LOWEST = -10;
    static final double HIGHEST = 90;
    static final double SMALLEST = 0.6;
    static final double LARGEST = 8;

    private static final int GRID = 0xFF1C221C;
    private static final int SHADOW = 0xFF2B332B;
    private static final int POST = 0xFF46545A;
    private static final int NODE = 0xFF8C9688;
    private static final int CHOSEN = 0xFFC8F02E;
    private static final int WRONG = 0xFFFF4B3E;
    /** Blocks between two lines on the ground, more under a large ride. */
    private static final int SQUARE = 8;
    private static final int SQUARES = 12;

    /** Where a ride is looked at from, in degrees; {@code zoom} 1 fits all of it in. */
    record View(double yaw, double pitch, double zoom) {

        static final View START = new View(35, 28, 1);

        /** Turned by a drag over the picture. */
        View turned(double right, double down) {
            double yaw = (this.yaw + right * 0.8) % 360;
            return new View(yaw, Math.max(LOWEST, Math.min(HIGHEST, pitch + down * 0.6)), zoom);
        }

        View zoomed(double steps) {
            return new View(yaw, pitch, Math.max(SMALLEST, Math.min(LARGEST, zoom * Math.pow(1.15, steps))));
        }
    }

    final int width;
    final int height;
    /** Row by row, alpha red green blue; 0 where nothing is. */
    final int[] pixels;
    private final float[] depth;
    private double cos;
    private double sin;
    private double up;
    private double over;
    private double scale;
    /** What is in the middle of the picture. */
    private double midX;
    private double midY;
    private double midZ;

    LineRaster(int width, int height) {
        this.width = width;
        this.height = height;
        pixels = new int[width * height];
        depth = new float[width * height];
    }

    /**
     * @param thick  how many pixels wide the track is
     * @param chosen the node to mark, or -1
     * @param wrong  the node something is wrong at, or -1
     * @param lit    whether marks of what is wrong show; false and true in turn makes them blink
     */
    void draw(RideLines ride, View view, int thick, int chosen, int wrong, boolean lit) {
        Arrays.fill(pixels, 0);
        Arrays.fill(depth, Float.NEGATIVE_INFINITY);
        look(ride, view, thick, chosen >= 0 ? chosen : wrong);
        float ground = 0;
        float[] posts = ride.posts();
        for (int i = 0; i + 3 < posts.length; i += 4) {
            ground = Math.min(ground, posts[i + 2]);
        }
        int thin = Math.max(1, thick / 3);
        grid(ride.reach(), ground, thin);
        float[] points = ride.points();
        for (int i = 3; i + 2 < points.length; i += 3) {
            line(points[i - 3], ground, points[i - 1], points[i], ground, points[i + 2], thin, SHADOW, -2);
        }
        for (int i = 0; i + 3 < posts.length; i += 4) {
            line(posts[i], posts[i + 2], posts[i + 1], posts[i], posts[i + 3], posts[i + 1], thin, POST, 0);
        }
        for (int i = 3; i + 2 < points.length; i += 3) {
            line(points[i - 3], points[i - 2], points[i - 1], points[i], points[i + 1], points[i + 2], thick,
                    ride.colours()[i / 3 - 1], 0);
        }
        float[] nodes = ride.nodes();
        for (int i = 0; i * 3 + 2 < nodes.length; i++) {
            boolean mark = i == chosen;
            if (i == wrong && lit) {
                spot(nodes, i, 3 * thick + 2, WRONG, 1000);
            }
            spot(nodes, i, mark ? 2 * thick + 2 : thick + 1, mark ? CHOSEN : NODE, mark ? 2000 : 1);
        }
        if (ride.stalled().length > 0 && lit) {
            spot(ride.stalled(), 0, 3 * thick, WRONG, 1000);
        }
    }

    private void look(RideLines ride, View view, int thick, int at) {
        double yaw = Math.toRadians(view.yaw());
        double pitch = Math.toRadians(view.pitch());
        cos = Math.cos(yaw);
        sin = Math.sin(yaw);
        up = Math.cos(pitch);
        over = Math.sin(pitch);
        double edge = 3.0 * thick;
        double tall = ride.reach() * Math.abs(over) + ride.height() / 2 * up;
        scale = view.zoom() * Math.min((width / 2.0 - edge) / ride.reach(), (height / 2.0 - edge) / Math.max(1, tall));
        // Closer by, the marked node moves into the middle.
        float[] nodes = ride.nodes();
        double share = at >= 0 && at * 3 + 2 < nodes.length ? Math.max(0, Math.min(1, view.zoom() - 1)) : 0;
        midX = share == 0 ? 0 : nodes[at * 3] * share;
        midY = ride.height() / 2 * (1 - share) + (share == 0 ? 0 : nodes[at * 3 + 1] * share);
        midZ = share == 0 ? 0 : nodes[at * 3 + 2] * share;
    }

    private double across(double x, double z) {
        return width / 2.0 + ((x - midX) * cos + (z - midZ) * sin) * scale;
    }

    private double down(double x, double y, double z) {
        return height / 2.0 + (((z - midZ) * cos - (x - midX) * sin) * over - (y - midY) * up) * scale;
    }

    private double near(double x, double y, double z) {
        return (y - midY) * over + ((z - midZ) * cos - (x - midX) * sin) * up;
    }

    private void grid(double reach, float ground, int thin) {
        double square = SQUARE;
        while (reach * 2 / square > SQUARES) {
            square *= 2;
        }
        int each = (int) Math.ceil(reach / square);
        double far = each * square;
        for (int i = -each; i <= each; i++) {
            line(i * square, ground, -far, i * square, ground, far, thin, GRID, -4);
            line(-far, ground, i * square, far, ground, i * square, thin, GRID, -4);
        }
    }

    /** @param closer how much nearer than it is it counts, in blocks */
    private void line(double x, double y, double z, double toX, double toY, double toZ, int thick, int colour,
            double closer) {
        double a = across(x, z);
        double b = down(x, y, z);
        double c = near(x, y, z) + closer;
        double da = across(toX, toZ) - a;
        double db = down(toX, toY, toZ) - b;
        double dc = near(toX, toY, toZ) + closer - c;
        // Zoomed in, only the part inside the picture is walked along.
        double[] span = {0, 1};
        if (!clip(a, da, width, thick, span) || !clip(b, db, height, thick, span)) {
            return;
        }
        int steps = (int) Math.ceil(Math.max(Math.abs(da), Math.abs(db)) * (span[1] - span[0]));
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? span[0] : span[0] + (span[1] - span[0]) * i / steps;
            square(a + da * t, b + db * t, thick, colour, (float) (c + dc * t));
        }
    }

    private static boolean clip(double from, double by, int size, int margin, double[] span) {
        if (Math.abs(by) < 1.0E-9) {
            return from >= -margin && from <= size + margin;
        }
        double in = (-margin - from) / by;
        double out = (size + margin - from) / by;
        span[0] = Math.max(span[0], Math.min(in, out));
        span[1] = Math.min(span[1], Math.max(in, out));
        return span[0] <= span[1];
    }

    private void spot(float[] places, int i, int size, int colour, double closer) {
        float x = places[i * 3];
        float y = places[i * 3 + 1];
        float z = places[i * 3 + 2];
        square(across(x, z), down(x, y, z), size, colour, (float) (near(x, y, z) + closer));
    }

    private void square(double a, double b, int size, int colour, float close) {
        int left = (int) Math.round(a - size / 2.0);
        int top = (int) Math.round(b - size / 2.0);
        for (int y = Math.max(0, top); y < Math.min(height, top + size); y++) {
            for (int x = Math.max(0, left); x < Math.min(width, left + size); x++) {
                int at = y * width + x;
                if (close >= depth[at]) {
                    depth[at] = close;
                    pixels[at] = colour;
                }
            }
        }
    }
}
