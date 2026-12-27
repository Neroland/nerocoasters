package za.co.neroland.nerocoasters.ride;

/** What a ride's track is made of. Better kinds of coaster cost better material. Append only. */
public enum Material {

    STEEL("steel"), TIMBER("timber"), ALLOY("alloy"), STARSTEEL("starsteel");

    private final String id;

    Material(String id) {
        this.id = id;
    }

    /** What its items are named after: {@code <id>_track}. */
    public String id() {
        return id;
    }

    /** The kind of coaster track laid by hand is until its first car says otherwise. */
    public Family first() {
        return switch (this) {
            case STEEL -> Family.STEEL;
            case TIMBER -> Family.MINE_TRAIN;
            case ALLOY -> Family.WING;
            case STARSTEEL -> Family.MAG;
        };
    }
}
