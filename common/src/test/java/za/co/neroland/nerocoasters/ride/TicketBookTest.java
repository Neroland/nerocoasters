package za.co.neroland.nerocoasters.ride;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.TicketBook.Answer;
import za.co.neroland.nerocoasters.ride.TicketBook.Ticket;

class TicketBookTest {

    private static final UUID GUEST = new UUID(1, 1);
    private static final String WORLD = "minecraft:overworld";
    private static final Ticket TICKET = new Ticket(WORLD, 3, 20);

    private final TicketBook book = new TicketBook();

    @Test
    void theSecondClickTakesTheTicket() {
        assertEquals(Answer.PRICE_SHOWN, book.ask(GUEST, TICKET, 0));
        assertNull(book.held(GUEST, WORLD, 3, 0));
        assertEquals(Answer.TAKEN, book.ask(GUEST, TICKET, TicketBook.CONFIRM));
        assertEquals(Answer.HELD, book.ask(GUEST, TICKET, TicketBook.CONFIRM));
        assertEquals(20, book.held(GUEST, WORLD, 3, TicketBook.CONFIRM).price());
        assertNull(book.held(GUEST, WORLD, 4, TicketBook.CONFIRM), "good for one ride only");
        assertNull(book.held(GUEST, "minecraft:the_nether", 3, TicketBook.CONFIRM));
        book.use(GUEST);
        assertFalse(book.mentions(GUEST));
    }

    @Test
    void aPriceThatWentUpIsShownAgain() {
        book.ask(GUEST, TICKET, 0);
        assertEquals(Answer.PRICE_SHOWN, book.ask(GUEST, new Ticket(WORLD, 3, 21), 10));
    }

    @Test
    void offersAndTicketsRunOut() {
        book.ask(GUEST, TICKET, 0);
        assertEquals(Answer.PRICE_SHOWN, book.ask(GUEST, TICKET, TicketBook.CONFIRM + 1));
        assertEquals(Answer.TAKEN, book.ask(GUEST, TICKET, TicketBook.CONFIRM + 2));
        long end = TicketBook.CONFIRM + 2 + TicketBook.VALID;
        assertNotNull(book.held(GUEST, WORLD, 3, end));
        assertNull(book.held(GUEST, WORLD, 3, end + 1));
        assertTrue(book.mentions(GUEST));
        book.prune(end + 1);
        assertFalse(book.mentions(GUEST));
    }

    @Test
    void aPlayerIsForgotten() {
        UUID other = new UUID(1, 2);
        book.ask(GUEST, TICKET, 0);
        book.ask(other, TICKET, 0);
        book.forget(GUEST);
        assertFalse(book.mentions(GUEST));
        assertTrue(book.mentions(other));
    }
}
