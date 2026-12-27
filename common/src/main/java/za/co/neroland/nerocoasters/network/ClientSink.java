package za.co.neroland.nerocoasters.network;

import za.co.neroland.nerocoasters.ride.Photo;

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

    default void flat(RidePayloads.FlatSync flat) {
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

    /** The share code the player asked for. */
    default void code(RidePayloads.PlanText code) {
    }

    default void desk(RidePayloads.DeskInfo desk) {
    }

    default void guide(RidePayloads.GuideSync guide) {
    }

    default void music(RidePayloads.RideMusic music) {
    }

    default void speaker(RidePayloads.SpeakerSong song) {
    }

    /** Opens the picture of an on-ride photo. Called by the item on its own client; nothing is sent for it. */
    default void photo(Photo photo) {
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
