package za.co.neroland.nerocoasters.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
//?}
//? if <1.21.9 {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.client.mesh.CarLook;
import za.co.neroland.nerocoasters.client.mesh.CartMesh;
import za.co.neroland.nerocoasters.client.mesh.Marks;
import za.co.neroland.nerocoasters.client.mesh.Mesh;
import za.co.neroland.nerocoasters.client.mesh.Prop;
import za.co.neroland.nerocoasters.client.mesh.RideSigns;
import za.co.neroland.nerocoasters.client.mesh.Skin;
import za.co.neroland.nerocoasters.client.mesh.SupportModel;
import za.co.neroland.nerocoasters.client.mesh.TrackMesh;
import za.co.neroland.nerocoasters.client.mesh.TrackModel;
import za.co.neroland.nerocoasters.client.mesh.ViewCone;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.ride.Spin;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Draws every ride of the world: the track out of prepared meshes, stretch by stretch, with its supports, its trains
 * and its Builder Cart, and see-through the plans that are not built yet. Nothing is worked out
 * per frame but what is in sight and where the cars are.
 */
public final class RideRenderer {

    /** Makes what is only planned paler than what stands. */
    private static final int PALE = OverlayTexture.pack(OverlayTexture.u(0.6F), OverlayTexture.v(false));
    public static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, "textures/entity/ride.png");
    /** Ticks after which a stretch looks up its light again. */
    private static final int LIGHT_EVERY = 40;
    private static final int MOVING_LIGHT = 5;
    private static final int REST = 200;
    /** How far the lights of a launch run in a tick, in blocks; less than half the way between two of them. */
    private static final double LAUNCH_RUN = 0.11;
    private static final double CAR_REACH = 3.3;
    private static final double SMALL_CAR = 160;
    /** Where the cart stands that builds a ride without a track: before its middle, and over the ground. */
    private static final double FLAT_CART = 3.4;
    private static final double FLAT_CART_UP = 0.35;

    private static final Mesh CART = CartMesh.body();
    private static final Mesh CRANE = CartMesh.crane();
    private static final Mesh LOAD = CartMesh.load();
    private static final Mesh BEACON = CartMesh.beacon(false);
    private static final Mesh BEACON_LIT = CartMesh.beacon(true);
    private static final Mesh WARNING = Marks.warning();
    private static final Mesh ARROW = Marks.arrow();
    static final int[] BRIGHT = {0xF000F0};

    private static int ticks;

    /** A mesh, its place from the camera, its turn, and its light: one value for each sample, or one for all. */
    record Draw(Mesh mesh, float x, float y, float z, @Nullable Quaternionf turn, float stretch, int[] light,
            float shift, float alpha) {

        Draw(Mesh mesh, float x, float y, float z, @Nullable Quaternionf turn, float stretch, int[] light,
                float shift) {
            this(mesh, x, y, z, turn, stretch, light, shift, 1);
        }

        Draw(Mesh mesh, Vec at, @Nullable Quaternionf turn, int[] light, float alpha) {
            this(mesh, at, turn, light, 0, alpha);
        }

        Draw(Mesh mesh, Vec at, @Nullable Quaternionf turn, int[] light, float shift, float alpha) {
            this(mesh, (float) at.x(), (float) at.y(), (float) at.z(), turn, 1, light, shift, alpha);
        }
    }

    /** What is drawn this frame: solid things, those that are seen through, and light. */
    record Frame(List<Draw> solid, List<Draw> clear, List<Draw> glow) {
    }

    private RideRenderer() {
    }

    /** Called from the level renderer each frame (see {@code LevelRendererMixin}). */
    //? if >=1.21.9 {
    public static void submit(LevelRenderState state, SubmitNodeCollector collector) {
        if (nothing() || state.cameraRenderState == null || state.cameraRenderState.pos == null) {
            return;
        }
        Frame frame = collect(state.cameraRenderState.pos, state.cameraRenderState.orientation, partialTicks(state));
        submit(collector, RenderTypes.entitySolid(TEXTURE), frame.solid, true);
        submit(collector, RenderTypes.entityTranslucent(TEXTURE), frame.clear, false);
        submit(collector, glow(), frame.glow, false);
    }

    private static void submit(SubmitNodeCollector collector, RenderType type, List<Draw> draws, boolean fronts) {
        if (!draws.isEmpty()) {
            collector.submitCustomGeometry(new PoseStack(), type,
                    (pose, out) -> put(out, draws, pose.pose(), pose.normal(), fronts));
        }
    }
    //?} else {
    /*// poseStack is the frame's own pose: before 1.20.5 it holds the camera's rotation, from 1.20.5 the model view does.
    public static void render(PoseStack poseStack, MultiBufferSource.BufferSource buffers,
            net.minecraft.client.Camera view, float partialTick) {
        if (nothing()) {
            return;
        }
        Frame frame = collect(view.getPosition(), view.rotation(), partialTick);
        render(poseStack, buffers, RenderTypes.entitySolid(TEXTURE), frame.solid, true);
        render(poseStack, buffers, RenderTypes.entityTranslucent(TEXTURE), frame.clear, false);
        render(poseStack, buffers, glow(), frame.glow, false);
    }

    private static void render(PoseStack poseStack, MultiBufferSource.BufferSource buffers, RenderType type,
            List<Draw> draws, boolean fronts) {
        if (!draws.isEmpty()) {
            put(buffers.getBuffer(type), draws, poseStack.last().pose(), poseStack.last().normal(), fronts);
            buffers.endBatch(type);
        }
    }
    *///?}

    //? if >=26.3 {
    private static float partialTicks(LevelRenderState state) {
        return state.worldPartialTicks;
    }
    //?}
    //? if >=1.21.9 <26.3 {
    /*private static float partialTicks(LevelRenderState state) {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }
    *///?}

    private static boolean nothing() {
        return ClientRides.rides().isEmpty() && ClientRides.plans().isEmpty() && !ShowEffects.drawn();
    }

    /** For a small model that glows. */
    static RenderType glow() {
        return RenderTypes.entityTranslucentEmissive(TEXTURE);
    }

    /** At the end of a client tick: the light, a few stretches at a time. */
    static void tick() {
        ticks++;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        for (ClientRide ride : ClientRides.rides()) {
            SupportModel supports = ride.supports();
            for (int i = 0; supports != null && i < supports.groups().length; i++) {
                if ((ticks + i * 7) % LIGHT_EVERY == 0 && supports.groups()[i].light != null) {
                    light(level, supports.groups()[i]);
                }
            }
            TrackModel model = ride.model();
            if (model == null) {
                continue;
            }
            List<TrackModel.Stretch> stretches = model.all();
            for (int i = 0; i < stretches.size(); i++) {
                if ((ticks + i * 7) % LIGHT_EVERY == 0) {
                    if (stretches.get(i).light != null) {
                        light(level, stretches.get(i));
                    }
                    stretches.get(i).rest(ticks - REST);
                }
            }
            for (int i = 0; i < model.props().size(); i++) {
                Prop prop = model.props().get(i);
                if ((ticks + i * 7) % LIGHT_EVERY == 0 && prop.light != null) {
                    light(level, prop);
                }
            }
            for (TrackModel.Moving piece : model.moving()) {
                // Often, for it may be on its way into a dark hall.
                if ((ticks + piece.number()) % MOVING_LIGHT == 0 && piece.light != null) {
                    light(level, ride, piece);
                }
            }
        }
        for (ClientPlan plan : ClientRides.plans()) {
            TrackModel model = plan.look().model();
            if (model != null && ticks % LIGHT_EVERY == 0) {
                for (TrackModel.Stretch stretch : model.all()) {
                    stretch.rest(ticks - REST);
                }
            }
        }
    }

    static Frame collect(Vec3 camera, Quaternionf turned, float partial) {
        List<Draw> draws = new ArrayList<>();
        Frame frame = new Frame(draws, new ArrayList<>(), new ArrayList<>());
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return frame;
        }
        Vector3f ahead = turned.transform(new Vector3f(0, 0, RideCamera.FACING));
        // A little wider than the setting, for whatever widens the view: speed, flying.
        ViewCone cone = ViewCone.of(ahead.x, ahead.y, ahead.z, minecraft.options.fov().get() * 1.3,
                (double) minecraft.getWindow().getWidth() / Math.max(1, minecraft.getWindow().getHeight()),
                minecraft.options.getEffectiveRenderDistance() * 16.0);
        for (ClientRide ride : ClientRides.rides()) {
            track(ride, level, camera, cone, partial, draws);
            supports(ride, level, camera, cone, draws);
            for (ClientTrain train : ride.trains()) {
                train(ride, train, level, camera, cone, partial, draws);
            }
            FlatRenderer.draw(ride, level, camera, cone, partial, ticks, draws, frame.glow);
            cart(ride, level, camera, cone, partial, frame);
        }
        for (ClientPlan plan : ClientRides.plans()) {
            ghost(plan, camera, cone, partial, frame.clear);
        }
        for (Vec arrow : BoardingHud.arrows()) {
            Vec at = from(arrow, camera).plus(new Vec(0, 0.08 * Math.sin((ticks + partial) * 0.15), 0));
            if (cone.sees(at.x(), at.y(), at.z(), 1)) {
                draws.add(new Draw(ARROW, at, new Quaternionf().rotateY((ticks + partial) * 0.05F), BRIGHT, 1));
            }
        }
        ShowEffects.draw(level, camera, cone, partial, draws, frame.glow);
        return frame;
    }

    private static void track(ClientRide ride, ClientLevel level, Vec3 camera, ViewCone cone, float partial,
            List<Draw> draws) {
        TrackModel model = ride.model();
        if (model == null) {
            return;
        }
        float shift = shift(ride.chain(partial));
        float run = shift((ticks + partial) * LAUNCH_RUN);
        RideSigns signs = ride.signs();
        Look look = new Look(level, cone, draws, shift, run, 1);
        for (TrackModel.Stretch stretch : model.stretches()) {
            stretch(look, stretch, from(stretch.middle(), camera), null, null, signs);
        }
        for (TrackModel.Moving piece : model.moving()) {
            if (piece.light == null) {
                light(level, ride, piece);
            }
            moving(look, piece, from(piece.track().middle(), camera), ride.phase(piece.number(), partial), piece.light);
        }
        for (TrackModel.Switch one : model.switches()) {
            swinging(look, one, camera, signs == null ? 0 : signs.thrown(one.number(), partial));
        }
        for (Prop prop : model.props()) {
            Vec at = from(prop.middle(), camera);
            if (!prop.seen(at.length()) || !cone.sees(at.x(), at.y(), at.z(), prop.radius())) {
                continue;
            }
            if (prop.light == null) {
                light(level, prop);
            }
            double turned = switch (prop.kind()) {
                case DRUM -> ride.chain(partial) / Prop.DRUM;
                case WHEEL -> ride.drive(partial) / Prop.WHEEL;
                default -> 0;
            };
            prop(prop, at, turned, signs != null && prop.kind() == Prop.Kind.SIGNAL && !signs.free(prop.number()), prop.light, 1,
                    draws);
        }
    }

    /** What the pieces of one track are drawn with. */
    private record Look(@Nullable ClientLevel level, ViewCone cone, List<Draw> draws, float shift, float run, float alpha) {
    }

    /** The links run forwards: the picture at a place is what was further back before. */
    private static float shift(double blocks) {
        double pixels = blocks * Skin.SCALE;
        return (float) (Skin.LINK - (pixels - Math.floor(pixels / Skin.LINK) * Skin.LINK)) / Skin.SIZE;
    }

    /**
     * Draws a stretch of track where it lies or where it has moved to.
     *
     * @param given its light when it is not its own
     */
    private static void stretch(Look look, TrackModel.Stretch stretch, Vec at, @Nullable Quaternionf turn, int @Nullable [] given,
            @Nullable RideSigns signs) {
        if (!look.cone.sees(at.x(), at.y(), at.z(), stretch.radius())) {
            return;
        }
        TrackMesh.Built built = stretch.look(at.length() - stretch.radius(), ticks);
        if (built.empty()) {
            return;
        }
        int[] light = given;
        if (light == null) {
            if (stretch.light == null && look.level != null) {
                light(look.level, stretch);
            }
            light = stretch.light == null ? BRIGHT : stretch.light;
        }
        look.draws.add(new Draw(built.track(), at, turn, light, look.alpha));
        if (built.glow().count() > 0) {
            look.draws.add(new Draw(built.glow(), at, turn, BRIGHT, look.alpha));
        }
        if (built.chain().count() > 0) {
            look.draws.add(new Draw(built.chain(), at, turn, built.chainShines() ? BRIGHT : light, look.shift, look.alpha));
        }
        if (built.run().count() > 0) {
            boolean lit = signs != null && signs.launching(stretch);
            look.draws.add(new Draw(built.run(), at, turn, lit ? BRIGHT : light, lit ? look.run : 0, look.alpha));
        }
    }

    /** Draws a piece of moving track at {@code phase}, with its deck and what it runs in. */
    private static void moving(Look look, TrackModel.Moving piece, Vec rest, double phase, int[] light) {
        if (!look.cone.sees(rest.x(), rest.y(), rest.z(), piece.radius())) {
            return;
        }
        Quaternionf turn = new Quaternionf().rotateY((float) -Math.toRadians(piece.mover().turned(phase)));
        look.draws.add(new Draw(piece.frame(rest.length() - piece.radius()), rest, null, light, look.alpha));
        look.draws.add(new Draw(piece.deck(rest.length() - piece.radius()), rest.plus(piece.shift(0, phase)), turn, light, look.alpha));
        for (int lane = 0; lane < piece.lanes(); lane++) {
            stretch(look, piece.track(), rest.plus(piece.shift(lane, phase)), turn, light, null);
        }
    }

    private static void swinging(Look look, TrackModel.Switch one, Vec3 camera, double thrown) {
        TrackModel.Stretch track = one.track(thrown);
        double angle = one.angle(thrown);
        Vec axis = one.axis();
        stretch(look, track, from(track.middle(), camera), angle == 0 ? null
                : new Quaternionf().rotateAxis((float) angle, (float) axis.x(), (float) axis.y(), (float) axis.z()), null, null);
    }

    private static void prop(Prop prop, Vec at, double turned, boolean second, int[] light, float alpha, List<Draw> draws) {
        if (prop.fixed().count() > 0) {
            draws.add(new Draw(prop.fixed(), at, null, light, alpha));
        }
        if (prop.looks().isEmpty()) {
            return;
        }
        boolean shines = prop.kind() == Prop.Kind.SIGNAL || prop.kind() == Prop.Kind.LAMP;
        Vec axis = prop.axis();
        Quaternionf turn = turned == 0 ? null : new Quaternionf().rotateAxis((float) (turned % (2 * Math.PI)), (float) axis.x(),
                (float) axis.y(), (float) axis.z());
        draws.add(new Draw(prop.looks().get(second ? 1 : 0), at, turn, shines ? BRIGHT : light, alpha));
    }

    private static void supports(ClientRide ride, ClientLevel level, Vec3 camera, ViewCone cone, List<Draw> draws) {
        SupportModel model = ride.supports();
        if (model == null) {
            return;
        }
        for (SupportModel.Group group : model.groups()) {
            Vec at = from(group.middle(), camera);
            if (!cone.sees(at.x(), at.y(), at.z(), group.radius())) {
                continue;
            }
            if (group.light == null) {
                light(level, group);
            }
            draws.add(new Draw(group.look(at.length() - group.radius()), at, null, group.light, 1));
        }
    }

    private static void cart(ClientRide ride, ClientLevel level, Vec3 camera, ViewCone cone, float partial,
            Frame frame) {
        ClientCart cart = ClientRides.cart(ride.id());
        TrackPath path = ride.path();
        ClientFlat flat = ride.flat();
        if (cart == null || path == null && flat == null) {
            return;
        }
        double s = cart.distance(partial);
        Vec place;
        Vec up = Vec.UP;
        Vec along;
        if (path != null) {
            place = path.position(s);
            up = path.up(s);
            along = path.direction(s);
        } else if (ride.whole() && !cart.working()) {
            return;
        } else {
            // It builds a frame from the ground in front of it.
            along = flat.flat().ahead().times(-1);
            place = flat.flat().middle().minus(along.times(FLAT_CART)).plus(up.times(FLAT_CART_UP));
        }
        Vec at = from(place, camera);
        if (!cone.sees(at.x(), at.y(), at.z(), CAR_REACH + 1)) {
            return;
        }
        float alpha = path == null ? 1 : clearOfTrain(ride, path, s, partial);
        if (alpha <= 0) {
            return;
        }
        List<Draw> draws = alpha < 1 ? frame.clear : frame.solid;
        Quaternionf turn = RideView.frame(along, up);
        int[] light = {light(level, place.plus(up.times(0.5)))};
        draws.add(new Draw(CART, at, turn, light, alpha));
        boolean lit = cart.lit();
        draws.add(new Draw(lit ? BEACON_LIT : BEACON, at, turn, lit ? BRIGHT : light, alpha));
        Vec pivot = at.plus(up.times(CartMesh.CRANE_UP)).plus(along.times(CartMesh.CRANE_AHEAD));
        Quaternionf crane = new Quaternionf(turn).rotateY((float) Math.toRadians(cart.crane(partial)));
        draws.add(new Draw(CRANE, pivot, crane, light, alpha));
        if (cart.loaded()) {
            draws.add(new Draw(LOAD, pivot, crane, light, alpha));
        }
    }

    /** How solid the cart is drawn: it fades out while a train stands where it drives, so the two never mix. */
    private static float clearOfTrain(ClientRide ride, TrackPath path, double s, float partial) {
        double clear = 1;
        for (ClientTrain train : ride.trains()) {
            for (int car = 0; car < train.cars(); car++) {
                double off = Math.abs(s - train.car(car, partial));
                if (path.closed()) {
                    off %= path.length();
                    off = Math.min(off, path.length() - off);
                }
                clear = Math.min(clear, off / CarLook.END - 0.5);
            }
        }
        return (float) Math.max(0, clear);
    }

    private static void ghost(ClientPlan plan, Vec3 camera, ViewCone cone, float partial, List<Draw> draws) {
        ClientPlan.Look look = plan.look();
        float alpha = plan.alpha(partial);
        if (look.path() == null || look.model() == null || look.supports() == null || look.sync() == null
                || alpha <= 0) {
            return;
        }
        GhostRun run = plan.run();
        TrackModel model = look.model();
        Look with = new Look(null, cone, draws, 0, 0, alpha);
        for (TrackModel.Stretch stretch : model.stretches()) {
            stretch(with, stretch, from(stretch.middle(), camera), null, BRIGHT, null);
        }
        for (TrackModel.Moving piece : model.moving()) {
            double phase = run == null ? 0 : run.phase(piece.number(), partial);
            moving(with, piece, from(piece.track().middle(), camera), phase, BRIGHT);
        }
        for (TrackModel.Switch one : model.switches()) {
            swinging(with, one, camera, 0);
        }
        for (Prop prop : model.props()) {
            Vec at = from(prop.middle(), camera);
            if (prop.seen(at.length()) && cone.sees(at.x(), at.y(), at.z(), prop.radius())) {
                prop(prop, at, 0, false, BRIGHT, alpha, draws);
            }
        }
        for (SupportModel.Group group : look.supports().groups()) {
            Vec at = from(group.middle(), camera);
            if (cone.sees(at.x(), at.y(), at.z(), group.radius())) {
                draws.add(new Draw(group.look(at.length() - group.radius()), at, null, BRIGHT, alpha));
            }
        }
        if (look.blocked().count() > 0) {
            draws.add(new Draw(look.blocked(), from(look.blockedAt(), camera), null, BRIGHT, alpha));
        }
        double stalled = look.sync().stalledAt();
        if (!Double.isNaN(stalled)) {
            float time = ticks + partial;
            Vec at = from(look.path().position(stalled), camera)
                    .plus(new Vec(0, 1.6 + 0.15 * Math.sin(time * 0.12), 0));
            if (cone.sees(at.x(), at.y(), at.z(), 2)) {
                draws.add(new Draw(WARNING, at, new Quaternionf().rotateY(time * 0.05F), BRIGHT, 0.95F));
            }
        }
        CarLook cars = CarLook.of(look.sync().livery());
        Spin spin = plan.spin();
        for (int i = 0; run != null && i < run.cars(); i++) {
            double s = run.car(i, partial);
            Vec at = from(run.position(s, partial), camera);
            if (cone.sees(at.x(), at.y(), at.z(), CAR_REACH)) {
                car(cars, i == 0, at, RideView.frame(run.direction(s, partial), look.path().up(s)), spin.at(s), BRIGHT,
                        Math.min(1, alpha * 1.6F), draws);
            }
        }
    }

    static Vec from(Vec at, Vec3 camera) {
        return new Vec(at.x() - camera.x, at.y() - camera.y, at.z() - camera.z);
    }

    private static void train(ClientRide ride, ClientTrain train, ClientLevel level, Vec3 camera, ViewCone cone, float partial,
            List<Draw> draws) {
        CarPlaces places = train.places(partial);
        if (places == null) {
            return;
        }
        Vec eye = new Vec(camera.x, camera.y, camera.z);
        CarLook look = CarLook.of(ride.drawn());
        // Where the light is looked up: by the riders, on the side of the track they are on.
        double beside = ride.drawn().family().hangs() ? -1.2 : 0.5;
        double raised = 1 - train.bars(partial);
        for (int i = 0; i < train.cars(); i++) {
            double s = train.car(i, partial);
            Vec at = places.position(s).minus(eye);
            if (!cone.sees(at.x(), at.y(), at.z(), CAR_REACH)) {
                continue;
            }
            Vec up = places.up(s);
            Vec along = places.along(s);
            Quaternionf turn = RideView.frame(along, up);
            int[] light = {light(level, at.plus(eye).plus(up.times(beside))), BRIGHT[0]};
            Quaternionf tub = car(look, i == 0, at, turn, ride.spin().at(s), light, 1, draws);
            if (at.length() > SMALL_CAR) {
                continue;
            }
            for (CarLook.Bars bars : look.bars()) {
                Quaternionf bar = new Quaternionf(tub);
                Vec pivot = at.plus(turned(tub, bars.pivot()));
                if (bars.back()) {
                    bar.rotateY((float) Math.PI);
                }
                bar.rotateX((float) Math.toRadians(bars.open() * raised));
                draws.add(new Draw(bars.mesh(), pivot, bar, light, 1));
            }
            if (i > 0) {
                double front = train.car(i - 1, partial);
                Vec from = at.plus(up.times(look.couplerUp())).plus(along.times(CarLook.END));
                Vec to = places.position(front).minus(eye).plus(places.up(front).times(look.couplerUp()))
                        .minus(places.along(front).times(CarLook.END));
                Vec way = to.minus(from);
                draws.add(new Draw(look.coupler(), (float) from.x(), (float) from.y(), (float) from.z(),
                        RideView.frame(way.unit(), up.without(way.unit()).unit()), (float) way.length(), light, 0));
            }
        }
    }

    /** Draws one car without its bars, and tells how its seats are turned. */
    private static Quaternionf car(CarLook look, boolean leads, Vec at, Quaternionf turn, double spin, int[] light,
            float alpha, List<Draw> draws) {
        draws.add(new Draw(look.body(leads), at, turn, light, alpha));
        Mesh tub = look.tub();
        if (tub == null) {
            return turn;
        }
        Quaternionf seats = new Quaternionf(turn).rotateY((float) Math.toRadians(spin));
        draws.add(new Draw(tub, at, seats, light, alpha));
        return seats;
    }

    static Vec turned(Quaternionf turn, Vec at) {
        Vector3f out = turn.transform(new Vector3f((float) at.x(), (float) at.y(), (float) at.z()));
        return new Vec(out.x, out.y, out.z);
    }

    private static void light(ClientLevel level, TrackModel.Stretch stretch) {
        int[] light = new int[stretch.samples()];
        for (int i = 0; i < light.length; i++) {
            light[i] = light(level, stretch.sample(i));
        }
        stretch.light = light;
    }

    private static void light(ClientLevel level, Prop prop) {
        int[] light = new int[prop.samples()];
        for (int i = 0; i < light.length; i++) {
            light[i] = light(level, prop.sample(i));
        }
        prop.light = light;
    }

    private static void light(ClientLevel level, ClientRide ride, TrackModel.Moving piece) {
        Vec at = piece.track().middle().plus(piece.shift(0, ride.phase(piece.number(), 1)));
        piece.light = new int[] {light(level, at)};
    }

    private static void light(ClientLevel level, SupportModel.Group group) {
        int[] light = new int[group.samples()];
        for (int i = 0; i < light.length; i++) {
            light[i] = light(level, group.sample(i));
        }
        group.light = light;
    }

    /** The light at a place or just above it, whichever is brighter: a track half inside a block is not black. */
    static int light(ClientLevel level, Vec at) {
        BlockPos pos = BlockPos.containing(at.x(), at.y(), at.z());
        int here = lightOf(level, pos);
        int above = lightOf(level, pos.above());
        return Math.max(here & 0xFFFF, above & 0xFFFF) | Math.max(here >>> 16, above >>> 16) << 16;
    }

    private static int lightOf(ClientLevel level, BlockPos pos) {
        //? if >=26.2 {
        return net.minecraft.util.LightCoordsUtil.getLightCoords(level, pos);
        //?} else if >=26.1 {
        /*return net.minecraft.client.renderer.LevelRenderer.getLightCoords(level, pos);
        *///?} else {
        /*return net.minecraft.client.renderer.LevelRenderer.getLightColor(level, pos);
        *///?}
    }

    /**
     * @param pose   a turn at most: the camera is where everything is measured from
     * @param fronts whether the backs of things are left out, which nobody sees when a render type culls them anyway
     */
    static void put(VertexConsumer out, List<Draw> draws, Matrix4f pose, Matrix3f normal, boolean fronts) {
        for (Draw draw : draws) {
            Matrix4f place = new Matrix4f(pose).translate(draw.x, draw.y, draw.z);
            Matrix3f turn = new Matrix3f(normal);
            if (draw.turn != null) {
                place.rotate(draw.turn).scale(1, 1, draw.stretch);
                turn.rotate(draw.turn);
            }
            put(out, draw, place, turn, fronts ? eye(draw) : null);
        }
    }

    /** Where the camera is in the measure of what is drawn. */
    private static Vector3f eye(Draw draw) {
        Vector3f eye = new Vector3f(-draw.x, -draw.y, -draw.z);
        if (draw.turn != null) {
            draw.turn.transformInverse(eye);
            eye.z /= draw.stretch;
        }
        return eye;
    }

    // The matrices are read once and each vertex is turned by hand.
    private static void put(VertexConsumer out, Draw draw, Matrix4f m, Matrix3f n, @Nullable Vector3f eye) {
        float m00 = m.m00();
        float m01 = m.m01();
        float m02 = m.m02();
        float m10 = m.m10();
        float m11 = m.m11();
        float m12 = m.m12();
        float m20 = m.m20();
        float m21 = m.m21();
        float m22 = m.m22();
        float m30 = m.m30();
        float m31 = m.m31();
        float m32 = m.m32();
        float n00 = n.m00();
        float n01 = n.m01();
        float n02 = n.m02();
        float n10 = n.m10();
        float n11 = n.m11();
        float n12 = n.m12();
        float n20 = n.m20();
        float n21 = n.m21();
        float n22 = n.m22();
        float[] floats = draw.mesh.floats();
        int[] ints = draw.mesh.ints();
        int[] light = draw.light;
        int clear = Math.round(draw.alpha * 255) << 24;
        boolean fades = draw.mesh.fades();
        int overlay = !fades && draw.alpha < 0.9F ? PALE : OverlayTexture.NO_OVERLAY;
        for (int i = 0, f = 0, k = 0; i < draw.mesh.count(); i++, f += Mesh.FLOATS, k += Mesh.INTS) {
            if (eye != null && i % 4 == 0 && draw.mesh.turnedAway(i, eye.x, eye.y, eye.z)) {
                i += 3;
                f += 3 * Mesh.FLOATS;
                k += 3 * Mesh.INTS;
                continue;
            }
            float x = floats[f];
            float y = floats[f + 1];
            float z = floats[f + 2];
            float nx = floats[f + 5];
            float ny = floats[f + 6];
            float nz = floats[f + 7];
            if (fades) {
                clear = Math.round(draw.alpha * (ints[k] >>> 24)) << 24;
            }
            vertex(out, m00 * x + m10 * y + m20 * z + m30, m01 * x + m11 * y + m21 * z + m31,
                    m02 * x + m12 * y + m22 * z + m32, ints[k] & 0xFFFFFF | clear, floats[f + 3], floats[f + 4] + draw.shift,
                    light[Math.min(ints[k + 1], light.length - 1)], overlay, n00 * nx + n10 * ny + n20 * nz,
                    n01 * nx + n11 * ny + n21 * nz, n02 * nx + n12 * ny + n22 * nz);
        }
    }

    private static void vertex(VertexConsumer out, float x, float y, float z, int colour, float u, float v, int light,
            int overlay, float nx, float ny, float nz) {
        //? if >=1.21 {
        out.addVertex(x, y, z, colour, u, v, overlay, light, nx, ny, nz);
        //?} else {
        /*out.vertex(x, y, z, ((colour >> 16 & 0xFF) + 0.5F) / 255.0F, ((colour >> 8 & 0xFF) + 0.5F) / 255.0F,
                ((colour & 0xFF) + 0.5F) / 255.0F, ((colour >>> 24) + 0.5F) / 255.0F, u, v,
                overlay, light, nx, ny, nz);
        *///?}
    }
}
