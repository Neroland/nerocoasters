package za.co.neroland.nerocoasters.track;

/**
 * One point the track runs through. The section belongs to the stretch that leaves this node.
 *
 * @param pos     where the track's centre line passes, in blocks
 * @param steered whether {@code yaw} and {@code pitch} fix the direction; otherwise it follows the neighbouring nodes
 * @param yaw     degrees, Minecraft's way round (0 is south, 90 is west)
 * @param pitch   degrees upwards; past 90 the track is upside down, so a loop is nodes at 0, 90, 180, 270 and 360
 * @param leaning whether {@code lean} fixes the lean; otherwise the track leans itself into the forces a train feels
 * @param lean    degrees, to the right when positive
 * @param section what the stretch after this node does
 * @param value   the number that section is set to, see {@link Section#setting}; 0 for the usual one
 */
public record TrackNode(Vec pos, boolean steered, float yaw, float pitch, boolean leaning, float lean, Section section,
        int value) {

    public TrackNode(Vec pos, boolean steered, float yaw, float pitch, boolean leaning, float lean, Section section) {
        this(pos, steered, yaw, pitch, leaning, lean, section, 0);
    }

    /** A node that follows its neighbours. */
    public static TrackNode free(Vec pos, Section section) {
        return new TrackNode(pos, false, 0, 0, false, 0, section);
    }

    /** A node with a fixed direction. */
    public static TrackNode steered(Vec pos, float yaw, float pitch, Section section) {
        return new TrackNode(pos, true, yaw, pitch, false, 0, section);
    }

    public TrackNode withSection(Section next) {
        return withSection(next, next == section ? value : 0);
    }

    public TrackNode withSection(Section next, int setting) {
        return new TrackNode(pos, steered, yaw, pitch, leaning, lean, next, setting);
    }

    /** What the section works with. */
    public int setting() {
        return section.setting(value);
    }

    public TrackNode withDirection(boolean fixed, float newYaw, float newPitch) {
        return new TrackNode(pos, fixed, newYaw, newPitch, leaning, lean, section, value);
    }

    public TrackNode withLean(boolean fixed, float degrees) {
        return new TrackNode(pos, steered, yaw, pitch, fixed, degrees, section, value);
    }

    /** The direction a steered node fixes. */
    public Vec direction() {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        return new Vec(-Math.sin(y) * Math.cos(p), Math.sin(p), Math.cos(y) * Math.cos(p));
    }

    /** The unleaned up direction a steered node fixes; it points down when the track is upside down. */
    public Vec up() {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        return new Vec(Math.sin(y) * Math.sin(p), Math.cos(p), -Math.cos(y) * Math.sin(p));
    }
}
