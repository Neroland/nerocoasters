package za.co.neroland.nerocoasters.item;

import za.co.neroland.nerocoasters.ride.Family;

/** A car of one kind of coaster. Used on a station, it joins the train. */
public class CarItem extends RideTool {

    private final Family family;

    public CarItem(Family family, Properties properties) {
        super(Job.ADD_CAR, properties);
        this.family = family;
    }

    public Family family() {
        return family;
    }
}
