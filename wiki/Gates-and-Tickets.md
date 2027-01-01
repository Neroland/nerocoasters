# Gates and tickets

![The gates and the waiting line](images/park-gates.jpg)

## The Entrance Gate

![A closed Entrance Gate](images/entrance-gate.png) ![An open Entrance Gate](images/entrance-gate-open.png)

Use the gate and it opens for 3 seconds, long enough to walk through. The rest of the time it blocks the way like a fence,
from both sides. If the ride costs something, the gate sells you a ticket first.

## The Exit Gate

![A closed Exit Gate](images/exit-gate.png) ![An open Exit Gate](images/exit-gate-open.png)

The Exit Gate opens by itself for whoever comes from the ride. From the front it stays shut. The front looks at you when
you place it, so stand where your guests will come out.

## Tickets

The owner sets the price on the [Control Desk](Control-Desk.md#the-park-tab). A ride is free until they do.

1. Use the Entrance Gate, or a car of the train if there is no gate. The game tells you the price.
2. Use it again within 10 seconds to take the ticket.
3. Take a seat. You pay when the train leaves, and not before.

Good to know:

- A ticket is good for 10 minutes and for one ride. If you never leave the station, you never pay.
- If you can't pay when the train is about to leave, you are set down first.
- If the price changes, you are shown the new one before you can take a ticket.
- The credits go to the ride's owner, or to [their company](Control-Desk.md#letting-a-company-run-your-ride).
- The owner, the people who help run the ride, server operators and players in creative mode ride for free.
- A ride that belongs to nobody is always free.

Tickets need a mod that keeps credits, such as NeroEconomy. Without one, every ride is free and the gates work all the
same.

Nobody is told who rode. The desk only counts runs, guests and the credits they paid, and a ticket is forgotten when it is used up, when its 10
minutes are over or when the server stops.

## Settings for a server

In `config/nerocoasters.properties`:

| Setting | Default | What it does |
|---------|---------|--------------|
| `ticketsEnabled` | `true` | Whether rides and photos can cost something at all. |
| `maxTicketPrice` | `1000` | The highest price an owner can set for a ticket or a photo, up to 10,000 credits. |

The recipes are on the [Park](Park.md#recipes) page.
