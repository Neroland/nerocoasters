package za.co.neroland.nerocoasters.menu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;

/** What the kinds of coaster and their paint are called. */
public final class Names {

    private static final String FAMILY = "nerocoasters.family.";

    private Names() {
    }

    public static Component family(Family family) {
        return Component.translatable(FAMILY + family.id());
    }

    /** One line on what it is like. */
    public static Component line(Family family) {
        return Component.translatable(FAMILY + family.id() + ".hint");
    }

    /** What its track is made of and how long its trains are. */
    public static Component facts(Family family) {
        return Component.translatable("nerocoasters.family.facts",
                Component.translatable("nerocoasters.material." + family.material().id()), family.mostCars());
    }

    public static Component coat(Livery.Coat coat) {
        return Component.translatable("nerocoasters.coat." + switch (coat) {
            case TRACK -> "track";
            case SUPPORTS -> "supports";
            case CARS -> "cars";
        });
    }

    /** A paint as in {@link Livery}: 0 is the kind's own colours. */
    public static Component paint(int paint) {
        return paint == 0 ? Component.translatable("nerocoasters.paint.own")
                : Component.translatable("color.minecraft." + DyeColor.byId(paint - 1).getName());
    }
}
