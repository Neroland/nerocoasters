package za.co.neroland.nerocoasters.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapLabel;
import za.co.neroland.nerolandcore.map.MapLayerConformance;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapQueryResult;
import za.co.neroland.nerolandcore.map.MapViewer;

import za.co.neroland.nerocoasters.park.RideHandles;
import za.co.neroland.nerocoasters.park.RideView;
import za.co.neroland.nerocoasters.park.Rides;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.track.Cell;

/** Core's conformance over both layers, and who sees which ride. */
class NeroCoastersMapLayersTest {

    //? if <1.20.3 {
    /*// Before 1.20.3 creating any registry key needs the game bootstrapped.
    static {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }
    *///?}

    private static final ResourceKey<Level> OVERWORLD = world("overworld");
    private static final ResourceKey<Level> END = world("the_end");

    private static ResourceKey<Level> world(String path) {
        return ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace(path));
    }

    private static final NeroCoastersMapSource SOURCE = new NeroCoastersMapSource() {
        @Override
        public List<RideView> rides(MinecraftServer server, String dimension) {
            return Rides.all().stream().filter(r -> r.dimension().equals(dimension)).toList();
        }

        @Override
        public List<int[]> track(MinecraftServer server, RideView ride) {
            return ride.flat() != null ? List.of() : List.of(new int[] {10, 20, 40, 20, 40, 300, 10, 300});
        }

        @Override
        public int[] ground(MinecraftServer server, RideView ride) {
            return ride.flat() == null ? null : new int[] {50, 50, 70, 70};
        }
    };

    private static MapViewer at(UUID who, int x, int z) {
        return MapViewer.forTest(who, null, OVERWORLD, new BlockPos(x, 64, z));
    }

    private static MapQueryResult query(MapViewer viewer) {
        MapLayerRegistry.register(new NeroCoastersMapLayers(SOURCE));
        return MapLayerRegistry.query("nerocoasters", viewer, OVERWORLD, MapBounds.around(0, 0, 512));
    }

    private static List<MapMarker> on(MapQueryResult result, Identifier layer) {
        return result.markers().stream().filter(m -> m.layer().equals(layer)).toList();
    }

    @Test
    void passesCoreConformance() {
        MapLayerConformance.create(new NeroCoastersMapLayers(SOURCE))
                .viewers(at(Rides.OWNER, 0, 0), at(Rides.STRANGER, 4, 0))
                .dimensions(OVERWORLD, END)
                .bounds(MapBounds.around(0, 0, 256))
                .farBounds(MapBounds.around(20_000, 20_000, 256))
                .forbiddenIds(Rides.THIRD, Rides.OPERATOR, Rides.OWNER)
                .expectEntitledSees(NeroCoastersMapLayers.RIDES, 2)
                .expectEntitledSees(NeroCoastersMapLayers.NEARBY, 4)
                .verify();
    }

    @Test
    void ownerAndOperatorSeeTheirRideFromAfar() {
        for (UUID who : List.of(Rides.OWNER, Rides.OPERATOR)) {
            for (MapViewer viewer : List.of(at(who, 3000, 0), MapViewer.forTest(who, null, null, null))) {
                MapQueryResult result = query(viewer);
                assertTrue(on(result, NeroCoastersMapLayers.NEARBY).isEmpty());
                assertEquals(1, result.lines().size());
                MapMarker marker = on(result, NeroCoastersMapLayers.RIDES).get(0);
                assertEquals("Red Comet", marker.label().text());
                assertEquals("rides", marker.card().section());
                assertEquals(Map.of("ride", RideHandles.of(Rides.own())), marker.card().params());
                assertEquals(List.of("close"), marker.card().actions());
            }
        }
    }

    @Test
    void aStrangerSeesOnlyWhatStandsNear() {
        MapQueryResult far = query(at(Rides.STRANGER, 3000, 0));
        assertTrue(far.markers().isEmpty() && far.lines().isEmpty() && far.areas().isEmpty());
        MapQueryResult near = query(at(Rides.STRANGER, 0, 0));
        assertTrue(on(near, NeroCoastersMapLayers.RIDES).isEmpty());
        List<MapMarker> markers = on(near, NeroCoastersMapLayers.NEARBY);
        assertEquals(List.of("Red Comet", "Big Wheel"), markers.stream().map(m -> m.label().text()).toList());
        assertEquals(1, near.areas().size());
        for (MapMarker marker : markers) {
            assertNull(marker.card(), "a card shows the rides of the one who looks");
            assertEquals(4, marker.details().size());
        }
    }

    @Test
    void theMarkerSaysWhatASignWould() {
        MapMarker marker = on(query(at(Rides.STRANGER, 0, 0)), NeroCoastersMapLayers.NEARBY).get(0);
        assertEquals(List.of("nerocoasters.family.timber", "map.nerocoasters.ride.ratings", "map.nerocoasters.ride.price",
                "map.nerocoasters.ride.wait"), marker.details().stream().map(MapLabel::text).toList());
        assertEquals(List.of("6.2", "5.0", "3.5"), marker.details().get(1).args());
    }

    @Test
    void aGuestIsToldWhetherTheyCanRide() {
        assertEquals("map.nerocoasters.ride.stopped", state(RideStatus.BROKEN, true));
        assertEquals("map.nerocoasters.ride.closed", state(RideStatus.BOARDING, false));
        assertEquals("map.nerocoasters.ride.wait", state(RideStatus.RUNNING, true));
        assertEquals("map.nerocoasters.ride.wait", state(null, true));
    }

    private static String state(RideStatus status, boolean open) {
        return NeroCoastersMapLayers.state(Rides.ride(Rides.WORLD, 9, null, List.of(), "", null, status, open,
                new Cell(0, 0, 0))).text();
    }
}
