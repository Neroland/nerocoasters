package za.co.neroland.nerocoasters.server;

import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerolandcore.economy.Businesses;
import za.co.neroland.nerolandcore.economy.CoreCurrencies;
import za.co.neroland.nerolandcore.economy.CurrencyApi;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.progression.CoasterMilestones;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.TicketBook;

/**
 * What a seat costs and who has a ticket. A guest agrees to the price at the gate or at a car, and pays the ride's owner
 * when the train leaves with them in it. A photo is paid for when they take it at a Photo Booth. Server thread only,
 * memory only; it tells nobody but the guest and logs nothing.
 */
public final class Tickets {

    private static final TicketBook BOOK = new TicketBook();
    private static final int PRUNE_EVERY = 200;

    private Tickets() {
    }

    /** What {@code ride} asks of a guest; 0 while nobody can be paid. */
    public static int price(Ride ride) {
        return asked(ride, ride.park().price());
    }

    /** What {@code ride} asks of a guest for a photo; 0 while nobody can be paid. */
    static int photoPrice(Ride ride) {
        return asked(ride, ride.park().photoPrice());
    }

    private static int asked(Ride ride, int price) {
        return ride.owner() == null || !NeroCoastersConfig.ticketsEnabled() || !CurrencyApi.hasRealProvider() ? 0
                : Math.min(price, NeroCoastersConfig.maxTicketPrice());
    }

    /** What a seat costs {@code player}: whoever runs the ride and creative builders sit for free. */
    static int price(ServerPlayer player, Ride ride) {
        return free(player, ride) ? 0 : price(ride);
    }

    /** What a photo costs {@code player}, by the same rule. */
    static int photoPrice(ServerPlayer player, Ride ride) {
        return free(player, ride) ? 0 : photoPrice(ride);
    }

    private static boolean free(ServerPlayer player, Ride ride) {
        return player.hasInfiniteMaterials() || TrackWork.mayRun(player, ride);
    }

    /** Whether {@code player} may take a seat now without another ticket. */
    static boolean covered(ServerPlayer player, Ride ride) {
        return price(player, ride) == 0
                || BOOK.held(player.getUUID(), world(player), ride.id(), now(player)) != null;
    }

    /**
     * Whether {@code player} may go in or sit down. If they still need a ticket this shows the price, and the next time
     * takes it.
     */
    public static boolean admit(ServerPlayer player, Ride ride) {
        if (covered(player, ride)) {
            return true;
        }
        if (!ride.open()) {
            say(player, "closed");
            return false;
        }
        int price = price(player, ride);
        if (CurrencyApi.getBalance(player.getUUID(), CoreCurrencies.CREDITS) < price) {
            say(player, "too_poor", price);
            return false;
        }
        TicketBook.Answer answer = BOOK.ask(player.getUUID(), new TicketBook.Ticket(world(player), ride.id(), price),
                now(player));
        boolean shown = answer == TicketBook.Answer.PRICE_SHOWN;
        say(player, shown ? "price" : "taken", price);
        return !shown;
    }

    /** The train leaves with {@code player}: they pay the owner. False when they have to get off. */
    static boolean pay(ServerPlayer player, RideStore store, Ride ride) {
        int price = price(player, ride);
        if (price == 0) {
            return true;
        }
        TicketBook.Ticket ticket = BOOK.held(player.getUUID(), world(player), ride.id(), now(player));
        if (ticket == null) {
            say(player, "none");
            return false;
        }
        int amount = Math.min(price, ticket.price());
        BOOK.use(player.getUUID());
        if (!transfer(player, store, ride, amount, "ride_ticket")) {
            say(player, "too_poor", amount);
            return false;
        }
        say(player, "paid", amount);
        CoasterMilestones.record(player.level().getServer(), ride.owner(), CoasterMilestones.FIRST_TICKET_SOLD);
        return true;
    }

    /** {@code player} takes a photo of {@code ride} for {@code price}. False when they cannot pay. */
    static boolean payPhoto(ServerPlayer player, RideStore store, Ride ride, int price) {
        if (!transfer(player, store, ride, price, "ride_photo")) {
            say(player, "photo_too_poor", price);
            return false;
        }
        say(player, "photo_paid", price);
        return true;
    }

    /** To the owner, or to the company of theirs they chose; the guest is not told which. */
    private static boolean transfer(ServerPlayer player, RideStore store, Ride ride, int amount, String reason) {
        if (!CurrencyApi.transfer(player.getUUID(), Businesses.payee(ride.owner(), ride.park().company().orElse(null)),
                CoreCurrencies.CREDITS, amount, NeroCoastersCommon.MOD_ID, reason)) {
            return false;
        }
        store.setPark(ride, ride.park().withPaid(amount));
        return true;
    }

    /** A line about tickets and gates on the action bar of {@code player}. */
    public static void say(ServerPlayer player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable("nerocoasters.ticket." + key, args));
    }

    private static String world(ServerPlayer player) {
        ServerLevel level = player.level();
        return level.dimension().identifier().toString();
    }

    private static long now(ServerPlayer player) {
        return player.level().getServer().getTickCount();
    }

    static void tick(long now) {
        if (now % PRUNE_EVERY == 0) {
            BOOK.prune(now);
        }
    }

    public static void forget(UUID player) {
        BOOK.forget(player);
    }

    public static boolean mentions(UUID player) {
        return BOOK.mentions(player);
    }

    static void clear() {
        BOOK.clear();
    }

    /** The book itself, for tests. */
    static TicketBook book() {
        return BOOK;
    }
}
