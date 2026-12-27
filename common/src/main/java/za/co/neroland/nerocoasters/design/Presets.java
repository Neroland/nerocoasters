package za.co.neroland.nerocoasters.design;

import java.util.List;

import za.co.neroland.nerocoasters.track.Vec;

/** Ready-made rides to start from. Plain Java. */
public final class Presets {

    /** Their lang keys are {@code nerocoasters.preset.<id>}. */
    public static final List<String> IDS = List.of("first_flight", "loop_and_screw", "sky_serpent");

    private Presets() {
    }

    /** Ready-made ride number {@code index}, its station starting at {@code at} and running towards {@code yaw}. */
    public static RidePlan of(int index, Vec at, float yaw) {
        throw new UnsupportedOperationException();
    }
}
