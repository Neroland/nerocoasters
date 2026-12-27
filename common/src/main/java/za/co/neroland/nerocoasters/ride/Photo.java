package za.co.neroland.nerocoasters.ride;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * An on-ride photo as numbers: the picture is drawn from them. Its rider is the only one who gets it, and it names nobody
 * unless that rider had their own name put on it. The other riders are only taken seats.
 *
 * @param ride   the name of the ride, or an empty string
 * @param livery the coaster and its paint
 * @param car    the number of the car, 0 for the first
 * @param seat   the rider's seat in it
 * @param taken  the taken seats of the car, a bit for each
 * @param arms   the seats whose rider had their arms up, a bit for each
 * @param speed  blocks a second
 * @param force  the G-force on the rider
 * @param height blocks above the lowest track of the ride
 * @param pitch  how steep the track was, in degrees, up is more
 * @param roll   how far it leaned, in degrees
 * @param day    the day of the world it was taken on
 * @param night  whether it was dark
 * @param name   the rider's name when they wanted it there
 */
public record Photo(String ride, Livery livery, int car, int seat, int taken, int arms, float speed, float force,
        float height, float pitch, float roll, long day, boolean night, Optional<String> name) {

    public static final Codec<Photo> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("ride", "").forGetter(Photo::ride),
            Ride.LIVERY.optionalFieldOf("livery", Livery.PLAIN).forGetter(Photo::livery),
            Codec.INT.optionalFieldOf("car", 0).forGetter(Photo::car),
            Codec.INT.optionalFieldOf("seat", 0).forGetter(Photo::seat),
            Codec.INT.optionalFieldOf("taken", 0).forGetter(Photo::taken),
            Codec.INT.optionalFieldOf("arms", 0).forGetter(Photo::arms),
            Codec.FLOAT.optionalFieldOf("speed", 0F).forGetter(Photo::speed),
            Codec.FLOAT.optionalFieldOf("force", 1F).forGetter(Photo::force),
            Codec.FLOAT.optionalFieldOf("height", 0F).forGetter(Photo::height),
            Codec.FLOAT.optionalFieldOf("pitch", 0F).forGetter(Photo::pitch),
            Codec.FLOAT.optionalFieldOf("roll", 0F).forGetter(Photo::roll),
            Codec.LONG.optionalFieldOf("day", 0L).forGetter(Photo::day),
            Codec.BOOL.optionalFieldOf("night", false).forGetter(Photo::night),
            Codec.STRING.optionalFieldOf("name").forGetter(Photo::name))
            .apply(i, Photo::new));

    /** With the rider's own name on it, or without a name. */
    public Photo signed(Optional<String> by) {
        return new Photo(ride, livery, car, seat, taken, arms, speed, force, height, pitch, roll, day, night, by);
    }
}
