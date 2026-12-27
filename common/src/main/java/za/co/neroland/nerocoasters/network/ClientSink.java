package za.co.neroland.nerocoasters.network;

/**
 * Where clientbound payloads land. Common code only sees this interface; the client installs its implementation from
 * its client entry point, so no client class loads on a dedicated server. Until then every payload is ignored.
 */
public interface ClientSink {

    ClientSink NONE = new ClientSink() { };

    default void ride(RidePayloads.RideSync ride) {
    }

    default void change(RidePayloads.RideChange change) {
    }

    default void traffic(RidePayloads.TrafficSync traffic) {
    }

    default void forget(RidePayloads.RideForget ride) {
    }

    default void plan(RidePayloads.PlanSync plan) {
    }

    default void test(RidePayloads.PlanTest test) {
    }

    default void cart(RidePayloads.CartSync cart) {
    }

    default void finished(RidePayloads.RideFinished ride) {
    }

    /** The installed sink. */
    final class Holder {
        private static volatile ClientSink sink = NONE;

        private Holder() {
        }

        public static ClientSink get() {
            return sink;
        }

        public static void install(ClientSink next) {
            sink = next == null ? NONE : next;
        }
    }
}
