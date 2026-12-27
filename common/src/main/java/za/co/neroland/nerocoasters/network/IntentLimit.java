package za.co.neroland.nerocoasters.network;

import java.util.Map;
import java.util.WeakHashMap;

/** Lets each sender do so much a second and no more. It forgets a sender together with their connection. */
final class IntentLimit<S> {

    private static final class Bucket {
        private double left;
        private long at;
    }

    private final double each;
    private final Map<S, Bucket> buckets = new WeakHashMap<>();

    /** @param each how many a second, and how many at once after a rest */
    IntentLimit(double each) {
        this.each = each;
    }

    synchronized boolean allows(S sender, long nanos) {
        Bucket bucket = buckets.get(sender);
        if (bucket == null) {
            bucket = new Bucket();
            bucket.left = each;
            bucket.at = nanos;
            buckets.put(sender, bucket);
        }
        bucket.left = Math.min(each, bucket.left + Math.max(0, nanos - bucket.at) / 1.0E9 * each);
        bucket.at = nanos;
        if (bucket.left < 1) {
            return false;
        }
        bucket.left--;
        return true;
    }
}
