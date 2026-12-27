package za.co.neroland.nerocoasters.ride;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The tickets taken since the server started. Asking once shows the price, asking again within {@link #CONFIRM} ticks
 * takes the ticket at that price; it is paid for and used up when the train leaves. Memory only: never saved, sent to
 * another player or logged. Pure.
 */
public final class TicketBook {

    /** How many ticks a shown price can be taken. */
    public static final long CONFIRM = 200;
    /** How many ticks a ticket is good for. */
    public static final long VALID = 12_000;

    /** A seat on ride {@code ride} of the world {@code world} for {@code price} credits. */
    public record Ticket(String world, int ride, int price) {

        boolean sameRide(Ticket other) {
            return ride == other.ride && world.equals(other.world);
        }
    }

    /** What came of asking for a ticket. */
    public enum Answer { PRICE_SHOWN, TAKEN, HELD }

    private record Entry(Ticket ticket, long until) { }

    private final Map<UUID, Entry> offers = new HashMap<>();
    private final Map<UUID, Entry> tickets = new HashMap<>();

    /** {@code player} asks for {@code wanted}. A new ticket replaces one for another ride. */
    public Answer ask(UUID player, Ticket wanted, long now) {
        if (held(player, wanted.world, wanted.ride, now) != null) {
            return Answer.HELD;
        }
        Entry offer = offers.get(player);
        if (offer != null && now <= offer.until && offer.ticket.equals(wanted)) {
            offers.remove(player);
            tickets.put(player, new Entry(wanted, now + VALID));
            return Answer.TAKEN;
        }
        offers.put(player, new Entry(wanted, now + CONFIRM));
        return Answer.PRICE_SHOWN;
    }

    /** The ticket {@code player} has for a ride, or null. */
    public Ticket held(UUID player, String world, int ride, long now) {
        Entry entry = tickets.get(player);
        return entry != null && now <= entry.until && entry.ticket.sameRide(new Ticket(world, ride, 0))
                ? entry.ticket : null;
    }

    /** The ticket of {@code player} is used up. */
    public void use(UUID player) {
        tickets.remove(player);
    }

    public void forget(UUID player) {
        offers.remove(player);
        tickets.remove(player);
    }

    public boolean mentions(UUID player) {
        return offers.containsKey(player) || tickets.containsKey(player);
    }

    /** Drops what ran out. */
    public void prune(long now) {
        offers.values().removeIf(entry -> now > entry.until);
        tickets.values().removeIf(entry -> now > entry.until);
    }

    public void clear() {
        offers.clear();
        tickets.clear();
    }
}
