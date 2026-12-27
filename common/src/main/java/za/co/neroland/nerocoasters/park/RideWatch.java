package za.co.neroland.nerocoasters.park;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

/**
 * Notices when a ride breaks down, is whole again or is built, for its owner's companion app. The first look only
 * learns how things stand, so a restart tells nobody old news. All of it is memory.
 */
public final class RideWatch {

    /** What the watch needs to know of a ride. */
    public record State(String dimension, int id, @Nullable UUID owner, int missing, boolean building) {

        private String key() {
            return id + "|" + dimension;
        }

        private boolean broken() {
            return missing > 0 && !building;
        }
    }

    /** Where the news goes. */
    public interface News {

        void brokeDown(UUID owner, State ride);

        void repaired(UUID owner, State ride);

        void built(UUID owner, State ride);

        /** None of the rides of {@code owner} is broken any more. */
        void allWell(UUID owner);
    }

    private Map<String, State> last;

    /** Forgets everything: a new server. */
    public void reset() {
        last = null;
    }

    /** Forgets that {@code player} owned anything. */
    public void forget(UUID player) {
        if (last != null) {
            last.replaceAll((key, was) -> player.equals(was.owner)
                    ? new State(was.dimension, was.id, null, was.missing, was.building) : was);
        }
    }

    public void look(Collection<State> rides, News news) {
        Map<String, State> before = last;
        Map<String, State> now = new HashMap<>();
        Set<UUID> worried = new HashSet<>();
        for (State ride : rides) {
            now.put(ride.key(), ride);
            if (ride.owner != null && ride.broken()) {
                worried.add(ride.owner);
            }
        }
        last = now;
        if (before == null) {
            return;
        }
        Set<UUID> relieved = new HashSet<>();
        for (State was : before.values()) {
            State ride = now.get(was.key());
            if (was.owner != null && was.broken() && (ride == null || !ride.broken())) {
                relieved.add(was.owner);
            }
            if (ride == null || ride.owner == null) {
                continue;
            }
            if (ride.broken() && was.missing == 0) {
                news.brokeDown(ride.owner, ride);
            } else if (ride.missing == 0 && was.building) {
                news.built(ride.owner, ride);
            } else if (ride.missing == 0 && was.broken()) {
                news.repaired(ride.owner, ride);
            }
        }
        relieved.removeAll(worried);
        relieved.forEach(news::allWell);
    }

    /** Whether it remembers {@code player}. */
    public boolean mentions(UUID player) {
        return last != null && last.values().stream().anyMatch(was -> player.equals(was.owner));
    }
}
