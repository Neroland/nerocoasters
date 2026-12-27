package za.co.neroland.nerocoasters.design;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * A ride as a text to share: {@code NC1-} and then its plan, packed. It holds the plan without its place in the world and
 * the name of the ride, never who made it or where. A code may come from anybody, so everything in it is checked and a
 * bad one is simply no plan. Plain Java.
 */
public final class PlanCode {

    public static final String PREFIX = "NC1-";
    /** The most characters a code may have; it has to fit a packet. */
    public static final int LONGEST = 32_000;
    /** The most characters of a name. */
    public static final int NAME_LENGTH = 32;

    static final int MOST_NODES = 1000;
    /** No plan of {@link #MOST_NODES} nodes unpacks to more. */
    private static final int MOST_BYTES = 40_000;
    /** The steps a place is kept in, to a block. */
    private static final int FINE = 4096;
    /** The steps an angle is kept in, to a degree. */
    private static final int ANGLE = 1000;
    private static final int MOST_DEGREES = 36_000;
    private static final int MOST_VALUE = 1000;
    private static final int CLOSED = 1;
    private static final int SUPPORTS = 2;
    private static final int STEERED = 1;
    private static final int LEANING = 2;
    private static final int SET = 4;

    /**
     * A plan with the name of its ride.
     *
     * @param name an empty string for a ride without one
     * @param plan its places count from the start of its station
     */
    public record Shared(String name, RidePlan plan) {
    }

    private PlanCode() {
    }

    /** The code of {@code plan}; null when there is nothing to share or it is too big for one. */
    public static @Nullable String write(String name, RidePlan plan) {
        if (plan.nodes().isEmpty() || plan.nodes().size() > MOST_NODES) {
            return null;
        }
        String code = PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(packed(bytes(name, plan)));
        // What cannot be read again is not worth sharing.
        return read(code) == null ? null : code;
    }

    /** What {@code code} holds; null when it is no code of a ride. */
    public static @Nullable Shared read(@Nullable String code) {
        if (code == null || code.length() > LONGEST || !code.startsWith(PREFIX)) {
            return null;
        }
        try {
            byte[] raw = unpacked(Base64.getUrlDecoder().decode(code.substring(PREFIX.length())));
            return raw == null ? null : new Reader(raw).shared();
        } catch (IllegalArgumentException | DataFormatException | IndexOutOfBoundsException bad) {
            return null;
        }
    }

    /** A copied text without the spaces and line breaks a chat or a page may have put into it. */
    public static String tidy(@Nullable String text) {
        // Longer than any code with a break after every few letters.
        return text == null || text.length() > 2 * LONGEST ? "" : text.replaceAll("\\s+", "");
    }

    /** {@code typed} as a name can be kept: one line of plain text, at most {@link #NAME_LENGTH} characters. */
    public static String name(@Nullable String typed) {
        StringBuilder out = new StringBuilder();
        int[] letters = typed == null ? new int[0] : typed.codePoints().toArray();
        boolean space = false;
        for (int i = 0; i < letters.length; i++) {
            int letter = letters[i];
            if (letter == '\u00A7') {
                // The letter behind it belongs to the colour code.
                i++;
                continue;
            }
            if (Character.isWhitespace(letter) || Character.isSpaceChar(letter)) {
                space = !out.isEmpty();
                continue;
            }
            int type = Character.getType(letter);
            if (type == Character.CONTROL || type == Character.FORMAT || type == Character.PRIVATE_USE
                    || type == Character.SURROGATE || type == Character.UNASSIGNED) {
                continue;
            }
            if (out.length() + (space ? 1 : 0) + Character.charCount(letter) > NAME_LENGTH) {
                break;
            }
            if (space) {
                out.append(' ');
                space = false;
            }
            out.appendCodePoint(letter);
        }
        return out.toString();
    }

    // ---- writing ----------------------------------------------------------------------------------------------

    private static byte[] bytes(String name, RidePlan placed) {
        RidePlan plan = PlanMoves.home(placed);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] letters = name(name).getBytes(StandardCharsets.UTF_8);
        number(out, letters.length);
        out.write(letters, 0, letters.length);
        number(out, (plan.closed() ? CLOSED : 0) | (plan.supports() ? SUPPORTS : 0));
        Livery livery = plan.livery();
        for (int part : new int[] {livery.family().ordinal(), livery.track(), livery.supports(), livery.cars(),
            plan.cars(), plan.trains(), plan.nodes().size()}) {
            number(out, part);
        }
        long[] last = new long[3];
        for (int i = 0; i < plan.nodes().size(); i++) {
            TrackNode node = plan.nodes().get(i);
            boolean set = node.value() != 0;
            number(out, (node.steered() ? STEERED : 0) | (node.leaning() ? LEANING : 0) | (set ? SET : 0));
            number(out, node.section().ordinal());
            number(out, plan.parts().get(i).ordinal());
            double[] at = {node.pos().x(), node.pos().y(), node.pos().z()};
            for (int axis = 0; axis < 3; axis++) {
                long now = Math.round(at[axis] * FINE);
                signed(out, now - last[axis]);
                last[axis] = now;
            }
            if (node.steered()) {
                signed(out, Math.round((double) node.yaw() * ANGLE));
                signed(out, Math.round((double) node.pitch() * ANGLE));
            }
            if (node.leaning()) {
                signed(out, Math.round((double) node.lean() * ANGLE));
            }
            if (set) {
                signed(out, node.value());
            }
        }
        return out.toByteArray();
    }

    private static void number(ByteArrayOutputStream out, long value) {
        long left = value;
        while ((left & ~0x7FL) != 0) {
            out.write((int) (left & 0x7F | 0x80));
            left >>>= 7;
        }
        out.write((int) left);
    }

    private static void signed(ByteArrayOutputStream out, long value) {
        number(out, value << 1 ^ value >> 63);
    }

    static byte[] packed(byte[] raw) {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        try {
            deflater.setInput(raw);
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] some = new byte[4096];
            while (!deflater.finished()) {
                out.write(some, 0, deflater.deflate(some));
            }
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }

    // ---- reading ----------------------------------------------------------------------------------------------

    /** Null when it is cut off, has something behind its end or would become too big. */
    private static byte @Nullable [] unpacked(byte[] packed) throws DataFormatException {
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(packed);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] some = new byte[4096];
            while (!inflater.finished()) {
                int count = inflater.inflate(some);
                if (count == 0 && !inflater.finished() || out.size() + count > MOST_BYTES) {
                    return null;
                }
                out.write(some, 0, count);
            }
            return inflater.getRemaining() > 0 ? null : out.toByteArray();
        } finally {
            inflater.end();
        }
    }

    /** Takes the plan apart again; an IllegalArgumentException or a step over the end means that it is none. */
    private static final class Reader {

        private final byte[] raw;
        private int at;

        Reader(byte[] raw) {
            this.raw = raw;
        }

        private static void check(boolean fine) {
            if (!fine) {
                throw new IllegalArgumentException();
            }
        }

        private long number() {
            long out = 0;
            for (int shift = 0; shift < 63; shift += 7) {
                byte some = raw[at++];
                out |= (long) (some & 0x7F) << shift;
                if (some >= 0) {
                    return out;
                }
            }
            throw new IllegalArgumentException();
        }

        /** A number of at least {@code least} and at most {@code most}. */
        private int number(int least, int most) {
            long out = number();
            check(out >= least && out <= most);
            return (int) out;
        }

        private long signed(long most) {
            long sent = number();
            long out = sent >>> 1 ^ -(sent & 1);
            check(out >= -most && out <= most);
            return out;
        }

        private float angle() {
            return (float) (signed((long) MOST_DEGREES * ANGLE) / (double) ANGLE);
        }

        private Shared shared() {
            int letters = number(0, 4 * NAME_LENGTH);
            check(at + letters <= raw.length);
            String name = name(new String(raw, at, letters, StandardCharsets.UTF_8));
            at += letters;
            int flags = number(0, CLOSED | SUPPORTS);
            Livery livery = new Livery(Family.byNumber(number(0, Family.values().length - 1)),
                    number(0, Livery.PAINTS - 1), number(0, Livery.PAINTS - 1), number(0, Livery.PAINTS - 1));
            int cars = number(0, 255);
            int trains = number(0, 255);
            int count = number(1, MOST_NODES);
            List<TrackNode> nodes = new ArrayList<>();
            List<Part> parts = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                node(nodes, parts);
            }
            check(at == raw.length);
            boolean closed = (flags & CLOSED) != 0;
            check(reach(nodes, closed) <= PlanReport.LONGEST);
            return new Shared(name, PlanMoves.home(new RidePlan(nodes, closed, parts, cars, (flags & SUPPORTS) != 0, livery,
                    trains)));
        }

        private void node(List<TrackNode> nodes, List<Part> parts) {
            int flags = number(0, STEERED | LEANING | SET);
            Section section = Section.byNumber(number(0, Section.values().length - 1));
            parts.add(Part.byNumber(number(0, Part.values().length - 1)));
            Vec last = nodes.isEmpty() ? Vec.ZERO : nodes.get(nodes.size() - 1).pos();
            // Whole steps of 1/4096 are exact in a double, so adding them up loses nothing.
            long most = (long) PlanReport.LONGEST * FINE;
            Vec pos = last.plus(new Vec((double) signed(most) / FINE, (double) signed(most) / FINE,
                    (double) signed(most) / FINE));
            boolean steered = (flags & STEERED) != 0;
            boolean leaning = (flags & LEANING) != 0;
            float yaw = steered ? angle() : 0;
            float pitch = steered ? angle() : 0;
            float lean = leaning ? angle() : 0;
            int value = (flags & SET) != 0 ? (int) signed(MOST_VALUE) : 0;
            nodes.add(new TrackNode(pos, steered, yaw, pitch, leaning, lean, section, value));
        }

        /** The shortest the track can be, in blocks. */
        private static double reach(List<TrackNode> nodes, boolean closed) {
            double out = 0;
            for (int i = closed ? 0 : 1; i < nodes.size(); i++) {
                out += nodes.get(i).pos().minus(nodes.get(Math.floorMod(i - 1, nodes.size())).pos()).length();
            }
            return out;
        }
    }
}
