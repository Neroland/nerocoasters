package za.co.neroland.nerocoasters.ride;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The photos of every player's last rides, until they are taken or run out. Memory only. Pure. */
public final class PhotoRolls {

    /** How many ticks a photo is kept. */
    public static final long KEPT = 12_000;
    /** The most photos a player has waiting; the oldest makes room. */
    public static final int MOST = 4;

    /**
     * Which ride a photo is of and what it cost when it was taken.
     *
     * @param world the id of the ride's dimension
     */
    public record Bill(String world, int ride, int price) {

        public static final Bill FREE = new Bill("", 0, 0);
    }

    private record Entry(Photo photo, Bill bill, long until) { }

    private final Map<UUID, List<Entry>> rolls = new HashMap<>();

    public void add(UUID player, Photo photo, Bill bill, long now) {
        List<Entry> roll = rolls.computeIfAbsent(player, p -> new ArrayList<>());
        roll.add(new Entry(photo, bill, now + KEPT));
        if (roll.size() > MOST) {
            roll.remove(0);
        }
    }

    /** The photos {@code player} can still take, the oldest first. */
    public List<Photo> of(UUID player, long now) {
        prune(now);
        return rolls.getOrDefault(player, List.of()).stream().map(Entry::photo).toList();
    }

    /** The bill of photo {@code index} of {@link #of}; free when there is none. */
    public Bill bill(UUID player, int index, long now) {
        prune(now);
        List<Entry> roll = rolls.getOrDefault(player, List.of());
        return index < 0 || index >= roll.size() ? Bill.FREE : roll.get(index).bill;
    }

    /** Takes photo {@code index} of {@link #of} off the roll; null when there is none. */
    public Photo take(UUID player, int index, long now) {
        prune(now);
        List<Entry> roll = rolls.get(player);
        if (roll == null || index < 0 || index >= roll.size()) {
            return null;
        }
        Photo photo = roll.remove(index).photo;
        prune(now);
        return photo;
    }

    public void forget(UUID player) {
        rolls.remove(player);
    }

    public boolean mentions(UUID player) {
        return rolls.containsKey(player);
    }

    /** Drops what ran out. */
    public void prune(long now) {
        rolls.values().forEach(roll -> roll.removeIf(entry -> now > entry.until));
        rolls.values().removeIf(List::isEmpty);
    }

    public void clear() {
        rolls.clear();
    }
}
