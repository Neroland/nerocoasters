package za.co.neroland.nerocoasters.map;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import za.co.neroland.nerolandcore.map.MapArea;
import za.co.neroland.nerolandcore.map.MapAreaStyle;
import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapCard;
import za.co.neroland.nerolandcore.map.MapLabel;
import za.co.neroland.nerolandcore.map.MapLayerInfo;
import za.co.neroland.nerolandcore.map.MapLayerProvider;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapLayerSink;
import za.co.neroland.nerolandcore.map.MapLine;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapScope;
import za.co.neroland.nerolandcore.map.MapViewer;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.link.RideLinkModule;
import za.co.neroland.nerocoasters.park.RideHandles;
import za.co.neroland.nerocoasters.park.RideView;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.physics.Rating;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.telemetry.NeroCoastersTelemetry;

/**
 * The rides for any map mod, through Core's map API. Core gives a layer one rule for who sees it, so there are two:
 * {@code nerocoasters:rides} has the rides a player owns or operates, wherever they are, and
 * {@code nerocoasters:rides_nearby} has every ride within {@link #NEAR} blocks, as anybody standing there can see it.
 * Both draw the track or the ground of a flat ride, and a marker at the station with what a sign would say. Nothing
 * says whose a ride is, who rides it or where its trains are.
 */
public final class NeroCoastersMapLayers implements MapLayerProvider {

    public static final Identifier RIDES = id("rides");
    public static final Identifier NEARBY = id("rides_nearby");
    /** How near a ride must be for somebody it does not belong to, in blocks. */
    static final int NEAR = 128;

    private static final int CAP = 256;
    private static final int FLAT = 0xFFC8F02E;

    private static final List<MapLayerInfo> LAYERS = List.of(
            MapLayerInfo.of(RIDES, "map.layer.nerocoasters.rides", id("ride"), MapScope.MEMBERS).withCap(CAP),
            MapLayerInfo.proximityBuilt(NEARBY, "map.layer.nerocoasters.rides_nearby", id("ride"))
                    .withProximityRadius(NEAR).withDefaults(true, true).withCap(CAP));

    private final NeroCoastersMapSource source;

    NeroCoastersMapLayers(NeroCoastersMapSource source) {
        this.source = Objects.requireNonNull(source);
    }

    /** Registers the layers with Core. A failure is logged and never stops the mod. */
    public static void register() {
        try {
            MapLayerRegistry.register(new NeroCoastersMapLayers(new ServerMapSource()));
        } catch (RuntimeException | LinkageError e) {
            NeroCoastersCommon.LOGGER.warn("[NeroCoasters] map layers not registered: {}", e.getClass().getSimpleName());
            NeroCoastersTelemetry.captureHandledException(e, "map", "register");
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, path);
    }

    @Override
    public String modId() {
        return NeroCoastersCommon.MOD_ID;
    }

    @Override
    public List<MapLayerInfo> layers() {
        return LAYERS;
    }

    @Override
    public void query(MapViewer viewer, ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        for (RideView ride : source.rides(viewer.server(), dimension.identifier().toString())) {
            boolean runs = ride.runBy(viewer.id());
            if (!runs && !viewer.dimension().filter(dimension::equals).isPresent()) {
                continue;
            }
            draw(new Canvas(RIDES, runs, viewer, dimension, bounds, sink),
                    new Canvas(NEARBY, true, viewer, dimension, bounds, sink), ride);
        }
    }

    /** One layer for one viewer. */
    private record Canvas(Identifier layer, boolean on, MapViewer viewer, ResourceKey<Level> dimension, MapBounds bounds,
            MapLayerSink sink) {

        boolean shows(MapBounds what) {
            return on && !sink.isFull(layer) && what.intersects(bounds)
                    && (!layer.equals(NEARBY) || viewer.within(dimension, what, NEAR));
        }
    }

    private void draw(Canvas own, Canvas near, RideView ride) {
        String handle = RideHandles.of(ride);
        List<int[]> track = source.track(own.viewer.server(), ride);
        int[] ground = source.ground(own.viewer.server(), ride);
        for (Canvas on : List.of(own, near)) {
            // The marker first: a layer that is full still says what is there.
            if (ride.at() != null && on.shows(new MapBounds(ride.at().x(), ride.at().z(), ride.at().x(), ride.at().z()))) {
                on.sink.marker(marker(on, handle, ride));
            }
            if (ground != null && on.shows(new MapBounds(ground[0], ground[1], ground[2], ground[3]))) {
                on.sink.area(new MapArea.Rect("ground/" + handle, on.layer, on.dimension,
                        MapAreaStyle.of(FLAT & 0x50FFFFFF, FLAT), ground[0], ground[1], ground[2], ground[3]));
            }
            int number = 0;
            for (int[] line : track) {
                for (int[] piece : TrackLine.pieces(line, MapLine.MAX_POINTS)) {
                    line(on, "track/" + handle + "/" + number++, ride, piece);
                }
            }
        }
    }

    private static void line(Canvas on, String id, RideView ride, int[] xz) {
        MapLine.Builder line = MapLine.builder(id, on.layer, on.dimension).argb(colour(ride.family())).label(label(ride));
        for (int i = 0; i < xz.length; i += 2) {
            line.point(xz[i], xz[i + 1]);
        }
        MapLine built = line.build();
        if (on.shows(built.bounds())) {
            on.sink.line(built);
        }
    }

    private static MapMarker marker(Canvas on, String handle, RideView ride) {
        MapMarker.Builder marker = MapMarker.builder("ride/" + handle, on.layer, on.dimension, ride.at().x(), ride.at().y(),
                ride.at().z()).icon(id("ride")).label(label(ride)).argb(ride.flat() != null ? FLAT : colour(ride.family()))
                .detail(MapLabel.translatable(ride.flat() != null ? "block.nerocoasters." + ride.kind()
                        : "nerocoasters.family." + ride.kind()))
                .detail(ratings(ride.rating()))
                .detail(ride.price() > 0 ? MapLabel.translatable("map.nerocoasters.ride.price", Integer.toString(ride.price()))
                        : MapLabel.translatable("map.nerocoasters.ride.free"))
                .detail(state(ride));
        if (on.layer.equals(RIDES) && NeroCoastersConfig.linkModuleEnabled()) {
            marker.card(MapCard.of(RideLinkModule.MODULE_ID, RideLinkModule.SECTION_RIDES)
                    .withParam(RideLinkModule.PARAM_RIDE, handle)
                    .withAction(ride.open() ? RideLinkModule.ACTION_CLOSE : RideLinkModule.ACTION_OPEN));
        }
        return marker.build();
    }

    private static MapLabel label(RideView ride) {
        return ride.name().isBlank() ? MapLabel.translatable("map.nerocoasters.ride.unnamed") : MapLabel.literal(ride.name());
    }

    private static MapLabel ratings(Rating rating) {
        return rating.equals(Rating.NONE) ? MapLabel.translatable("map.nerocoasters.ride.unrated")
                : MapLabel.translatable("map.nerocoasters.ride.ratings", one(rating.excitement()), one(rating.intensity()),
                        one(rating.nausea()));
    }

    private static String one(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    /** What a guest wants to know: whether they can ride, and how soon. */
    static MapLabel state(RideView ride) {
        if (ride.building()) {
            return MapLabel.translatable("map.nerocoasters.ride.building");
        }
        if (!ride.open() || ride.status() == RideStatus.CLOSED) {
            return MapLabel.translatable("map.nerocoasters.ride.closed");
        }
        if (ride.status() != null && !ride.status().well()) {
            return MapLabel.translatable("map.nerocoasters.ride.stopped");
        }
        return ride.waiting() > 0 ? MapLabel.translatable("map.nerocoasters.ride.wait", Integer.toString(ride.waiting()))
                : MapLabel.translatable("map.nerocoasters.ride.open");
    }

    /** Every kind of coaster has its colour. */
    private static int colour(Family family) {
        return switch (family) {
            case STEEL -> 0xFFC8F02E;
            case MINE_TRAIN -> 0xFFB5743A;
            case TIMBER -> 0xFFE3B778;
            case SPINNER -> 0xFFF2C230;
            case INVERTED -> 0xFFE8564A;
            case WING -> 0xFF4FA8F0;
            case SINGLE_RAIL -> 0xFFB48CF2;
            case MAG -> 0xFF4FE0D0;
        };
    }
}
