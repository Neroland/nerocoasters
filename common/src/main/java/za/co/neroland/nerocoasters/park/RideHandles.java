package za.co.neroland.nerocoasters.park;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Collection;
import java.util.HexFormat;

import org.jetbrains.annotations.Nullable;

/**
 * What a ride is called on the map and in the companion app: twelve hex digits made from its world, its number and
 * something random. A handle says nothing about where the ride is or whose it is, and every server start makes new ones.
 */
public final class RideHandles {

    public static final int LENGTH = 12;

    private static volatile byte[] salt = fresh();

    private RideHandles() {
    }

    private static byte[] fresh() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return bytes;
    }

    /** Every handle given out before is worth nothing from now on. */
    public static void rotate() {
        salt = fresh();
    }

    public static String of(RideView ride) {
        return of(ride.dimension(), ride.id());
    }

    public static String of(String dimension, int id) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            sha.update(salt);
            sha.update(ByteBuffer.allocate(4).putInt(id).array());
            sha.update(dimension.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(sha.digest()).substring(0, LENGTH);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is missing", e);
        }
    }

    public static boolean wellFormed(@Nullable String handle) {
        return handle != null && handle.length() == LENGTH
                && handle.chars().allMatch(c -> c >= '0' && c <= '9' || c >= 'a' && c <= 'f');
    }

    /** The ride of {@code among} with this handle, or null. */
    public static @Nullable RideView find(Collection<RideView> among, @Nullable String handle) {
        if (wellFormed(handle)) {
            for (RideView ride : among) {
                if (of(ride).equals(handle)) {
                    return ride;
                }
            }
        }
        return null;
    }
}
