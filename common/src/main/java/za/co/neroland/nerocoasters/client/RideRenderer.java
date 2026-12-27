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
import za.co.neroland.nerocoasters.client.mesh.CarMesh;
import za.co.neroland.nerocoasters.client.mesh.Mesh;
import za.co.neroland.nerocoasters.client.mesh.Skin;
import za.co.neroland.nerocoasters.client.mesh.TrackMesh;
import za.co.neroland.nerocoasters.client.mesh.TrackModel;
import za.co.neroland.nerocoasters.client.mesh.ViewCone;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Draws every ride of the world: the track out of prepared meshes, stretch by stretch, and its train on top. Nothing is
 * worked out per frame but what is in sight and where the cars are.
 */
public final class RideRenderer {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, "textures/entity/ride.png");
    /** Ticks after which a stretch looks up its light again. */
    private static final int LIGHT_EVERY = 40;
    private static final int REST = 200;
    private static final double CAR_REACH = 2.5;
    private static final double SMALL_CAR = 160;

    private static final Mesh FIRST = CarMesh.body(true);
    private static final Mesh OTHER = CarMesh.body(false);
    private static final Mesh BAR = CarMesh.bar();
    private static final Mesh COUPLER = CarMesh.coupler();

    private static int ticks;

    /** A mesh, its place from the camera, its turn, and its light: one value for each sample, or one for all. */
    private record Draw(Mesh mesh, float x, float y, float z, @Nullable Quaternionf turn, float stretch, int[] light,
            float shift) {
    }

    private RideRenderer() {
    }

    /** Called from the level renderer each frame (see {@code LevelRendererMixin}). */
    //? if >=1.21.9 {
    public static void submit(LevelRenderState state, SubmitNodeCollector collector) {
        if (ClientRides.rides().isEmpty() || state.cameraRenderState == null || state.cameraRenderState.pos == null) {
            return;
        }
        List<Draw> draws = collect(state.cameraRenderState.pos, state.cameraRenderState.orientation,
                partialTicks(state));
        if (!draws.isEmpty()) {
            collector.submitCustomGeometry(new PoseStack(), type(),
                    (pose, out) -> put(out, draws, pose.pose(), pose.normal()));
        }
    }
    //?} else {
    /*// poseStack is the frame's own pose: before 1.20.5 it holds the camera's rotation, from 1.20.5 the model view does.
    public static void render(PoseStack poseStack, MultiBufferSource.BufferSource buffers,
            net.minecraft.client.Camera view, float partialTick) {
        if (ClientRides.rides().isEmpty()) {
            return;
        }
        List<Draw> draws = collect(view.getPosition(), view.rotation(), partialTick);
        if (!draws.isEmpty()) {
            RenderType type = type();
            put(buffers.getBuffer(type), draws, poseStack.last().pose(), poseStack.last().normal());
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

    private static RenderType type() {
        return RenderTypes.entitySolid(TEXTURE);
    }

    /** At the end of a client tick: the light, a few stretches at a time. */
    static void tick() {
        ticks++;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        for (ClientRide ride : ClientRides.rides()) {
            TrackModel model = ride.model();
            if (model == null) {
                continue;
            }
            TrackModel.Stretch[] stretches = model.stretches();
            for (int i = 0; i < stretches.length; i++) {
                if ((ticks + i * 7) % LIGHT_EVERY == 0) {
                    if (stretches[i].light != null) {
                        light(level, stretches[i]);
                    }
                    stretches[i].rest(ticks - REST);
                }
            }
        }
    }

    private static List<Draw> collect(Vec3 camera, Quaternionf turned, float partial) {
        List<Draw> draws = new ArrayList<>();
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return draws;
        }
        Vector3f ahead = turned.transform(new Vector3f(0, 0, RideCamera.FACING));
        // A little wider than the setting, for whatever widens the view: speed, flying.
        ViewCone cone = ViewCone.of(ahead.x, ahead.y, ahead.z, minecraft.options.fov().get() * 1.3,
                (double) minecraft.getWindow().getWidth() / Math.max(1, minecraft.getWindow().getHeight()),
                minecraft.options.getEffectiveRenderDistance() * 16.0);
        for (ClientRide ride : ClientRides.rides()) {
            track(ride, level, camera, cone, partial, draws);
            train(ride, level, camera, cone, partial, draws);
        }
        return draws;
    }

    private static void track(ClientRide ride, ClientLevel level, Vec3 camera, ViewCone cone, float partial,
            List<Draw> draws) {
        TrackModel model = ride.model();
        if (model == null) {
            return;
        }
        // The links run forwards: the picture at a place is what was further back before.
        double pixels = ride.chain(partial) * Skin.SCALE;
        float shift = (float) (Skin.LINK - (pixels - Math.floor(pixels / Skin.LINK) * Skin.LINK)) / Skin.SIZE;
        for (TrackModel.Stretch stretch : model.stretches()) {
            Vec at = stretch.middle();
            double x = at.x() - camera.x;
            double y = at.y() - camera.y;
            double z = at.z() - camera.z;
            if (!cone.sees(x, y, z, stretch.radius())) {
                continue;
            }
            if (stretch.light == null) {
                light(level, stretch);
            }
            TrackMesh.Built built = stretch.look(Math.sqrt(x * x + y * y + z * z) - stretch.radius(), ticks);
            draws.add(new Draw(built.track(), (float) x, (float) y, (float) z, null, 1, stretch.light, 0));
            if (built.chain().count() > 0) {
                draws.add(new Draw(built.chain(), (float) x, (float) y, (float) z, null, 1, stretch.light, shift));
            }
        }
    }

    private static void train(ClientRide ride, ClientLevel level, Vec3 camera, ViewCone cone, float partial,
            List<Draw> draws) {
        TrackPath path = ride.path();
        if (path == null) {
            return;
        }
        Vec eye = new Vec(camera.x, camera.y, camera.z);
        float open = (float) -Math.toRadians(CarMesh.BAR_OPEN * (1 - ride.bars(partial)));
        for (int i = 0; i < ride.cars(); i++) {
            double s = ride.car(i, partial);
            Vec at = path.position(s).minus(eye);
            if (!cone.sees(at.x(), at.y(), at.z(), CAR_REACH)) {
                continue;
            }
            Vec up = path.up(s);
            Vec along = path.direction(s);
            Quaternionf turn = RideView.frame(along, up);
            int[] light = {light(level, at.plus(eye).plus(up.times(0.5)))};
            draws.add(new Draw(i == 0 ? FIRST : OTHER, (float) at.x(), (float) at.y(), (float) at.z(), turn, 1, light, 0));
            if (at.length() > SMALL_CAR) {
                continue;
            }
            Quaternionf bar = new Quaternionf(turn).rotateX(open);
            for (int row = 0; row < CarPlaces.SEATS / 2; row++) {
                Vec pivot = at.plus(up.times(CarMesh.PIVOT_UP))
                        .plus(along.times(CarPlaces.along(row) + CarMesh.PIVOT_AHEAD));
                draws.add(new Draw(BAR, (float) pivot.x(), (float) pivot.y(), (float) pivot.z(), bar, 1, light, 0));
            }
            if (i > 0) {
                double front = ride.car(i - 1, partial);
                Vec from = at.plus(up.times(CarMesh.COUPLER_UP)).plus(along.times(CarMesh.COUPLER_END));
                Vec to = path.position(front).minus(eye).plus(path.up(front).times(CarMesh.COUPLER_UP))
                        .minus(path.direction(front).times(CarMesh.COUPLER_END));
                Vec way = to.minus(from);
                draws.add(new Draw(COUPLER, (float) from.x(), (float) from.y(), (float) from.z(),
                        RideView.frame(way.unit(), up.without(way.unit()).unit()), (float) way.length(), light, 0));
            }
        }
    }

    private static void light(ClientLevel level, TrackModel.Stretch stretch) {
        int[] light = new int[stretch.samples()];
        for (int i = 0; i < light.length; i++) {
            light[i] = light(level, stretch.sample(i));
        }
        stretch.light = light;
    }

    /** The light at a place or just above it, whichever is brighter: a track half inside a block is not black. */
    private static int light(ClientLevel level, Vec at) {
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

    private static void put(VertexConsumer out, List<Draw> draws, Matrix4f pose, Matrix3f normal) {
        for (Draw draw : draws) {
            Matrix4f place = new Matrix4f(pose).translate(draw.x, draw.y, draw.z);
            Matrix3f turn = new Matrix3f(normal);
            if (draw.turn != null) {
                place.rotate(draw.turn).scale(1, 1, draw.stretch);
                turn.rotate(draw.turn);
            }
            put(out, draw, place, turn);
        }
    }

    // The matrices are read once and each vertex is turned by hand.
    private static void put(VertexConsumer out, Draw draw, Matrix4f m, Matrix3f n) {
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
        for (int i = 0, f = 0, k = 0; i < draw.mesh.count(); i++, f += Mesh.FLOATS, k += Mesh.INTS) {
            float x = floats[f];
            float y = floats[f + 1];
            float z = floats[f + 2];
            float nx = floats[f + 5];
            float ny = floats[f + 6];
            float nz = floats[f + 7];
            vertex(out, m00 * x + m10 * y + m20 * z + m30, m01 * x + m11 * y + m21 * z + m31,
                    m02 * x + m12 * y + m22 * z + m32, ints[k], floats[f + 3], floats[f + 4] + draw.shift,
                    light[Math.min(ints[k + 1], light.length - 1)], n00 * nx + n10 * ny + n20 * nz,
                    n01 * nx + n11 * ny + n21 * nz, n02 * nx + n12 * ny + n22 * nz);
        }
    }

    private static void vertex(VertexConsumer out, float x, float y, float z, int colour, float u, float v, int light,
            float nx, float ny, float nz) {
        //? if >=1.21 {
        out.addVertex(x, y, z, colour, u, v, OverlayTexture.NO_OVERLAY, light, nx, ny, nz);
        //?} else {
        /*out.vertex(x, y, z, ((colour >> 16 & 0xFF) + 0.5F) / 255.0F, ((colour >> 8 & 0xFF) + 0.5F) / 255.0F,
                ((colour & 0xFF) + 0.5F) / 255.0F, ((colour >>> 24) + 0.5F) / 255.0F, u, v,
                OverlayTexture.NO_OVERLAY, light, nx, ny, nz);
        *///?}
    }
}
