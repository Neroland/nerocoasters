package za.co.neroland.nerocoasters.ride;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;

/**
 * How a ride is run for its guests. Beside the owner, its operators are the only players a ride names; who rode it is
 * never kept, {@code runs} and {@code guests} are totals.
 *
 * @param operators the players who may run it like its owner: every button of the Control Desk but this list
 * @param price     what a seat costs a guest, in credits; 0 is free
 * @param every     the seconds between two trains with {@link Dispatch#TIMER}
 * @param mobs      whether villagers and animals may take a seat by themselves
 * @param runs      the trains that left with a rider since it was built
 * @param guests    the seats that were taken on them
 * @param photoPrice what a photo costs a guest at a Photo Booth, in credits; 0 is free
 * @param takings   the credits guests paid the owner for seats and photos
 */
public record Park(List<UUID> operators, int price, int every, boolean mobs, long runs, long guests,
        int photoPrice, long takings) {

    public static final Park NEW = new Park(List.of(), 0, 60, false, 0, 0, 0, 0);
    public static final int MOST_OPERATORS = 16;
    public static final int HIGHEST_PRICE = 10_000;
    public static final int SHORTEST = 15;
    public static final int LONGEST = 600;

    public static final Codec<Park> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.listOf().optionalFieldOf("operators", List.of()).forGetter(Park::operators),
            Codec.INT.optionalFieldOf("price", 0).forGetter(Park::price),
            Codec.INT.optionalFieldOf("every", NEW.every).forGetter(Park::every),
            Codec.BOOL.optionalFieldOf("mobs", false).forGetter(Park::mobs),
            Codec.LONG.optionalFieldOf("runs", 0L).forGetter(Park::runs),
            Codec.LONG.optionalFieldOf("guests", 0L).forGetter(Park::guests),
            Codec.INT.optionalFieldOf("photo_price", 0).forGetter(Park::photoPrice),
            Codec.LONG.optionalFieldOf("takings", 0L).forGetter(Park::takings))
            .apply(i, Park::new));

    public Park {
        operators = operators.stream().distinct().limit(MOST_OPERATORS).toList();
        price = Math.max(0, Math.min(HIGHEST_PRICE, price));
        every = Math.max(SHORTEST, Math.min(LONGEST, every));
        runs = Math.max(0, runs);
        guests = Math.max(0, guests);
        photoPrice = Math.max(0, Math.min(HIGHEST_PRICE, photoPrice));
        takings = Math.max(0, takings);
    }

    /** With {@code player} as one of its operators, or without them. */
    public Park withOperator(UUID player, boolean operator) {
        List<UUID> next = new ArrayList<>(operators);
        next.remove(player);
        if (operator) {
            next.add(player);
        }
        return new Park(next, price, every, mobs, runs, guests, photoPrice, takings);
    }

    public Park withPrice(int next) {
        return new Park(operators, next, every, mobs, runs, guests, photoPrice, takings);
    }

    public Park withEvery(int seconds) {
        return new Park(operators, price, seconds, mobs, runs, guests, photoPrice, takings);
    }

    public Park withMobs(boolean allowed) {
        return new Park(operators, price, every, allowed, runs, guests, photoPrice, takings);
    }

    /** One more train left, with {@code riders} on it. */
    public Park withRun(int riders) {
        return new Park(operators, price, every, mobs, runs + 1, guests + riders, photoPrice, takings);
    }

    public Park withPhotoPrice(int next) {
        return new Park(operators, price, every, mobs, runs, guests, next, takings);
    }

    /** With {@code credits} more in the takings. */
    public Park withPaid(long credits) {
        return new Park(operators, price, every, mobs, runs, guests, photoPrice, takings + Math.max(0, credits));
    }

    /** For a ride whose owner is gone: the takings were theirs. */
    public Park withoutTakings() {
        return new Park(operators, price, every, mobs, runs, guests, photoPrice, 0);
    }
}
