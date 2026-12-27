package za.co.neroland.nerocoasters.ride;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.BlockPos;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.design.RidePlan;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

class WorksTest {

    private static Works again(Works works) {
        return Works.CODEC.parse(JsonOps.INSTANCE, Works.CODEC.encodeStart(JsonOps.INSTANCE, works).result().orElseThrow())
                .result().orElseThrow();
    }

    @Test
    void everythingIsSaved() {
        RidePlan plan = RidePlan.of(List.of(TrackNode.free(new Vec(1.25, 2, 3), Section.STATION),
                TrackNode.steered(new Vec(9, 2, 3), 90, 5, Section.LIFT)), false, 3, Livery.PLAIN).withSupports(false).withTrains(4);
        Works works = Works.NONE.withPlan(plan).withSupports(List.of(new Support(4.5, 3.5, 1, 7.25)))
                .withBuilding(true, true).withDesigner(new BlockPos(5, 6, 7)).withCart(true, true).withReopen(true);
        assertEquals(works, again(works));
        assertEquals(Works.NONE, again(Works.NONE));
    }

    @Test
    void aPlanFromBeforeHasOneTrain() {
        RidePlan plan = RidePlan.of(List.of(TrackNode.free(new Vec(1, 2, 3), Section.STATION),
                TrackNode.free(new Vec(9, 2, 3), Section.TRACK)), false, 3, Livery.PLAIN);
        JsonObject saved = Works.CODEC.encodeStart(JsonOps.INSTANCE, Works.NONE.withPlan(plan.withTrains(5))).result()
                .orElseThrow().getAsJsonObject();
        saved.getAsJsonObject("plan").remove("trains");
        assertEquals(plan, Works.CODEC.parse(JsonOps.INSTANCE, saved).result().orElseThrow().plan());
        assertEquals(1, plan.trains());
        assertEquals(RideTrack.MOST_TRAINS, plan.withTrains(99).trains());
        assertEquals(1, plan.withTrains(0).trains());
        assertEquals(3, plan.withTrains(3).withCars(2).withLivery(Livery.of(Family.TIMBER)).withSupports(true).trains());
    }

    @Test
    void anEmptyRecordIsARideNoDesignerTouched() {
        assertEquals(Works.NONE, Works.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).result().orElseThrow());
    }
}
