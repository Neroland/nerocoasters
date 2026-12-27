package za.co.neroland.nerocoasters.server;

import java.util.UUID;

import za.co.neroland.nerocoasters.ride.Photo;
import za.co.neroland.nerocoasters.ride.PhotoRolls;
import za.co.neroland.nerocoasters.ride.TicketBook;

/** Lets tests of other packages fill what the server remembers of its guests. */
public final class ParkMemory {

    private ParkMemory() {
    }

    public static void offer(UUID player, TicketBook.Ticket ticket) {
        Tickets.book().ask(player, ticket, 0);
    }

    public static void photo(UUID player, Photo photo) {
        PhotoBook.rolls().add(player, photo, PhotoRolls.Bill.FREE, 0);
    }

    public static void clear() {
        Tickets.clear();
        PhotoBook.clear();
    }
}
