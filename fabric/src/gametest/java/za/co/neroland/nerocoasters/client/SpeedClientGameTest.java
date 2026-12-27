package za.co.neroland.nerocoasters.client;

import java.util.Arrays;
import java.util.List;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import za.co.neroland.nerocoasters.design.Presets;
import za.co.neroland.nerocoasters.design.RidePlan;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.server.TrackWork;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * DEV ONLY: measures what the rides cost, in the package of the renderer to see its parts. It runs alone, when the
 * environment has {@code NEROCOASTERS_SPEED}, and writes lines that start with {@code speed:} to the log.
 */
@SuppressWarnings("UnstableApiUsage")
public final class SpeedClientGameTest implements FabricClientGameTest {

    private static final int BIG = 9;
    private static final int BUSY = 11;
    private static final int BUSY_RIDES = 7;
    private static final int TICKS = 600;
    private static final int FRAMES = 400;

    /** Whether only the speed is measured. */
    public static boolean asked() {
        return System.getenv("NEROCOASTERS_SPEED") != null;
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!asked()) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> {
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            settings.setAllowCommands(true);
        }).create()) {
            context.getInput().resizeWindow(1280, 720);
            context.runOnClient(mc -> mc.options.renderDistance().set(16));
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("execute as @a run tp @s 0 -20 -60 0 15");
            context.waitTicks(200);
            world.getServer().runOnServer(server -> idle(server, "no ride"));
            world.getServer().runOnServer(server -> build(server, BIG, -60, 0));
            context.waitTicks(300);
            context.takeScreenshot("speed_big");
            context.runOnClient(mc -> frames(mc, "one big coaster"));
            world.getServer().runOnServer(server -> {
                ServerLevel level = server.overworld();
                List.copyOf(RideStore.get(level).rides()).forEach(ride -> TrackWork.removeShow(level, ride));
                for (int i = 0; i < BUSY_RIDES; i++) {
                    build(server, BUSY, -150 + 100 * (i % 4), 100 * (i / 4));
                }
            });
            context.waitTicks(400);
            context.takeScreenshot("speed_busy");
            context.runOnClient(mc -> frames(mc, "seven rides"));
            world.getServer().runOnServer(SpeedClientGameTest::ticks);
            context.waitTicks(200);
            world.getServer().runOnServer(server -> idle(server, "seven rides"));
        }
    }

    private static void build(MinecraftServer server, int preset, int x, int z) {
        RidePlan plan = Presets.of(preset, new Vec(x + 0.5, -58.5, z + 0.5), 0);
        Ride ride = TrackWork.buildShow(server.overworld(), plan.nodes(), plan.cars(), plan.livery(), plan.trains());
        say("built %s with %d pieces and %d supports", Presets.IDS.get(preset),
                RideStore.get(server.overworld()).pieces(ride).size(), ride.works().supports().size());
    }

    private static void idle(MinecraftServer server, String what) {
        say("%s: a whole server tick takes %.3f ms", what, server.getAverageTickTimeNanos() / 1e6);
    }

    /** The rides alone, tick after tick. */
    private static void ticks(MinecraftServer server) {
        int trains = 0;
        for (Ride ride : RideStore.get(server.overworld()).rides()) {
            RideRun run = RideServer.run(server.overworld(), ride);
            trains += run == null || run.traffic() == null ? 0 : run.traffic().trains().size();
        }
        long[] took = new long[TICKS];
        for (int i = -TICKS; i < TICKS; i++) {
            long from = System.nanoTime();
            RideServer.tick(server);
            took[Math.max(0, i)] = System.nanoTime() - from;
        }
        report(trains + " trains, server tick", took);
    }

    /** What a frame costs before the graphics card gets it: finding what is in sight, and its corners. */
    private static void frames(Minecraft minecraft, String what) {
        Camera camera = minecraft.gameRenderer.mainCamera();
        long[] collect = new long[FRAMES];
        long[] put = new long[FRAMES];
        int corners = 0;
        int draws = 0;
        Matrix4f pose = new Matrix4f();
        Matrix3f normal = new Matrix3f();
        try (ByteBufferBuilder memory = new ByteBufferBuilder(1 << 24)) {
            for (int i = -FRAMES; i < FRAMES; i++) {
                long from = System.nanoTime();
                RideRenderer.Frame frame = RideRenderer.collect(camera.position(), camera.rotation(), 0.5F);
                long found = System.nanoTime();
                BufferBuilder out = new BufferBuilder(memory, RenderTypes.entitySolid(RideRenderer.TEXTURE).primitiveTopology(),
                        DefaultVertexFormat.ENTITY);
                fill(out, frame.solid(), pose, normal);
                fill(out, frame.glow(), pose, normal);
                long done = System.nanoTime();
                try (MeshData mesh = out.build()) {
                    corners = mesh == null ? 0 : mesh.drawState().vertexCount();
                }
                draws = frame.solid().size() + frame.glow().size();
                collect[Math.max(0, i)] = found - from;
                put[Math.max(0, i)] = done - found;
            }
        }
        say("%s: %d meshes with %d corners in sight", what, draws, corners);
        report(what + ", finding", collect);
        report(what + ", corners", put);
    }

    private static void fill(VertexConsumer out, List<RideRenderer.Draw> draws, Matrix4f pose, Matrix3f normal) {
        RideRenderer.put(out, draws, pose, normal);
    }

    private static void report(String what, long[] took) {
        double mean = Arrays.stream(took).average().orElse(0) / 1e6;
        Arrays.sort(took);
        say("%s: mean %.3f ms, middle %.3f ms, 99%% %.3f ms", what, mean, took[took.length / 2] / 1e6,
                took[took.length * 99 / 100] / 1e6);
    }

    private static void say(String line, Object... args) {
        System.out.println("speed: " + String.format(java.util.Locale.ROOT, line, args));
    }
}
