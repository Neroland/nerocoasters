package za.co.neroland.nerocoasters.client;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.blaze3d.vertex.PoseStack;

import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import net.minecraft.client.Minecraft;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
//? if >=1.21.9 {
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.block.RideDesignerBlockEntity;
import za.co.neroland.nerocoasters.client.mesh.Mesh;
import za.co.neroland.nerocoasters.client.mesh.RideLines;

/** The ride of a Ride Designer as a small glowing model that turns slowly above its table. */
//? if >=1.21.9 {
public final class HologramRenderer
        implements BlockEntityRenderer<RideDesignerBlockEntity, HologramRenderer.State> {
//?} else {
/*public final class HologramRenderer implements BlockEntityRenderer<RideDesignerBlockEntity> {
*///?}

    private static final int RANGE = 24;
    private static final double SIZE = 0.9;
    private static final float ABOVE = 0.95F;
    private static final float ALPHA = 0.85F;
    /** Degrees a tick. */
    private static final float TURN = 0.8F;

    /** A ride's lines change rarely: each gets its model once. */
    private static final Map<RideLines, Mesh> MODELS = new WeakHashMap<>();

    @Override
    public int getViewDistance() {
        return RANGE;
    }

    /** NeoForge asks for this; it is above the block, so the block's own box is not enough. */
    public AABB getRenderBoundingBox(RideDesignerBlockEntity designer) {
        BlockPos pos = designer.getBlockPos();
        return new AABB(pos.getX() - 0.1, pos.getY(), pos.getZ() - 0.1, pos.getX() + 1.1, pos.getY() + 2,
                pos.getZ() + 1.1);
    }

    @Override
    public boolean shouldRender(RideDesignerBlockEntity designer, Vec3 camera) {
        BlockPos pos = designer.getBlockPos();
        double x = pos.getX() + 0.5 - camera.x;
        double y = pos.getY() + ABOVE + SIZE / 2 - camera.y;
        double z = pos.getZ() + 0.5 - camera.z;
        double away = Math.sqrt(x * x + y * y + z * z);
        return away <= RANGE && ClientRides.lines(designer.ride()) != null && (away < 3 || inView(x, y, z, away));
    }

    private static boolean inView(double x, double y, double z, double away) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.options.getCameraType().isFirstPerson()) {
            return true;
        }
        Vec3 look = minecraft.player.getViewVector(1.0F);
        return look.x * x + look.y * y + look.z * z > -0.2 * away;
    }

    private static @Nullable Mesh model(RideDesignerBlockEntity designer) {
        RideLines lines = ClientRides.lines(designer.ride());
        return lines == null ? null : MODELS.computeIfAbsent(lines, of -> of.model(SIZE));
    }

    private static float turn(RideDesignerBlockEntity designer, float partial) {
        long time = designer.getLevel() == null ? 0 : designer.getLevel().getGameTime();
        // One full turn is a whole number of ticks, so nothing is lost however old the world is.
        return (float) Math.toRadians((time % 450 + partial) * TURN);
    }

    private static List<RideRenderer.Draw> draws(Mesh model, float turn) {
        return List.of(new RideRenderer.Draw(model, 0.5F, ABOVE, 0.5F, new Quaternionf().rotateY(turn), 1,
                RideRenderer.BRIGHT, 0, ALPHA));
    }

    //? if >=1.21.9 {
    /** What is drawn this frame. */
    public static final class State extends BlockEntityRenderState {
        private @Nullable Mesh model;
        private float turn;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RideDesignerBlockEntity designer, State state, float partial, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(designer, state, partial, camera, breaking);
        state.model = model(designer);
        state.turn = turn(designer, partial);
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        Mesh model = state.model;
        if (model != null && model.count() > 0) {
            List<RideRenderer.Draw> draws = draws(model, state.turn);
            collector.submitCustomGeometry(stack, RideRenderer.glow(),
                    (pose, out) -> RideRenderer.put(out, draws, pose.pose(), pose.normal(), false));
        }
    }
    //?} else {
    /*private static void draw(RideDesignerBlockEntity designer, float partial, PoseStack stack,
            MultiBufferSource buffers) {
        Mesh model = model(designer);
        if (model != null && model.count() > 0) {
            RideRenderer.put(buffers.getBuffer(RideRenderer.glow()), draws(model, turn(designer, partial)),
                    stack.last().pose(), stack.last().normal(), false);
        }
    }
    *///?}
    //? if >=1.21.5 <1.21.9 {
    /*@Override
    public void render(RideDesignerBlockEntity designer, float partial, PoseStack stack, MultiBufferSource buffers,
            int light, int overlay, Vec3 camera) {
        draw(designer, partial, stack, buffers);
    }
    *///?}
    //? if <1.21.5 {
    /*@Override
    public void render(RideDesignerBlockEntity designer, float partial, PoseStack stack, MultiBufferSource buffers,
            int light, int overlay) {
        draw(designer, partial, stack, buffers);
    }
    *///?}
}
