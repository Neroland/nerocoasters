package za.co.neroland.nerocoasters.client;

import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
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
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
//? if >=1.21.9 {
import net.minecraft.util.FormattedCharSequence;
//?}
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.block.RideSignBlockEntity;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.menu.Names;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.RideStatus;

/** Writes on the front of a Ride Sign what its ride is called, how wild it is, what it costs and how long the wait is. */
//? if >=1.21.9 {
public final class SignRenderer implements BlockEntityRenderer<RideSignBlockEntity, SignRenderer.State> {
//?} else {
/*public final class SignRenderer implements BlockEntityRenderer<RideSignBlockEntity> {
*///?}

    private static final int RANGE = 24;
    /** The face of the sign from the middle of its block, a hair in front of the panel. */
    private static final float FACE = 6 / 16F + 0.004F;
    private static final int BRIGHT = 0xF000F0;

    @Override
    public int getViewDistance() {
        return RANGE;
    }

    @Override
    public boolean shouldRender(RideSignBlockEntity sign, Vec3 camera) {
        Direction front = front(sign);
        double x = sign.getBlockPos().getX() + 0.5 - camera.x;
        double y = sign.getBlockPos().getY() + 0.5 - camera.y;
        double z = sign.getBlockPos().getZ() + 0.5 - camera.z;
        // Seen from the front only, and never from far away.
        return x * x + y * y + z * z < RANGE * RANGE
                && x * front.getStepX() + z * front.getStepZ() < -FACE && sign.shown() != null;
    }

    private static Direction front(RideSignBlockEntity sign) {
        return sign.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
    }

    private static List<SignLayout.Line> lines(RideSignBlockEntity sign) {
        RideSignBlockEntity.@Nullable Shown shown = sign.shown();
        return shown == null ? List.of() : SignLayout.lines(words(shown), Minecraft.getInstance().font::width);
    }

    private static SignLayout.Words words(RideSignBlockEntity.Shown shown) {
        String kind = shown.family() < 0
                ? say("block.nerocoasters." + FlatKind.byNumber(-1 - shown.family()).id())
                : Names.family(Family.byNumber(shown.family())).getString();
        String name = shown.name().isBlank() ? say("nerocoasters.sign.unnamed") : shown.name();
        String price = shown.price() <= 0 ? say("nerocoasters.sign.free") : say("nerocoasters.sign.price", shown.price());
        int minutes = (shown.waitSeconds() + 59) / 60;
        String wait = shown.waitSeconds() <= 0 ? say("nerocoasters.sign.no_wait") : say("nerocoasters.sign.wait", minutes);
        String why = SignLayout.banner(RideStatus.byNumber(shown.state()));
        return new SignLayout.Words(name, kind,
                List.of(say("nerocoasters.sign.excitement"), say("nerocoasters.sign.intensity"), say("nerocoasters.sign.nausea")),
                List.of(rating(shown.excitement()), rating(shown.intensity()), rating(shown.nausea())), price, wait,
                why == null ? null : say("nerocoasters.sign." + why), "broken".equals(why));
    }

    private static String say(String key, Object... with) {
        return Component.translatable(key, with).getString();
    }

    private static String rating(float value) {
        return value > 0 ? String.format(Locale.ROOT, "%.1f", value) : "-";
    }

    /** Puts the pen on the face's top left corner, one step to a pixel of the block. */
    private static void face(PoseStack stack, Direction front) {
        stack.translate(0.5F, 0.5F, 0.5F);
        stack.rotateDegrees(Axis.YP, -front.toYRot());
        stack.translate(-SignLayout.WIDE / 32, 5 / 16F, FACE);
        stack.scale(1 / 16F, -1 / 16F, 1 / 16F);
    }

    //? if >=1.21.9 {
    /** What is drawn this frame. */
    public static final class State extends BlockEntityRenderState {
        private List<SignLayout.Line> lines = List.of();
        private Direction front = Direction.NORTH;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RideSignBlockEntity sign, State state, float partial, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(sign, state, partial, camera, breaking);
        state.lines = lines(sign);
        state.front = front(sign);
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        stack.pushPose();
        face(stack, state.front);
        for (SignLayout.Line line : state.lines) {
            stack.pushPose();
            stack.translate(line.x(), line.y(), 0);
            stack.scale(line.size(), line.size(), line.size());
            FormattedCharSequence text = Component.literal(line.text()).getVisualOrderText();
            collector.submitText(stack, 0, 0, text, false, Font.DisplayMode.POLYGON_OFFSET, BRIGHT, line.colour(), 0, 0);
            stack.popPose();
        }
        stack.popPose();
    }
    //?} else {
    /*private static void draw(RideSignBlockEntity sign, PoseStack stack, MultiBufferSource buffers) {
        stack.pushPose();
        face(stack, front(sign));
        for (SignLayout.Line line : lines(sign)) {
            stack.pushPose();
            stack.translate(line.x(), line.y(), 0);
            stack.scale(line.size(), line.size(), line.size());
            Minecraft.getInstance().font.drawInBatch(line.text(), 0, 0, line.colour(), false, stack.last().pose(), buffers,
                    Font.DisplayMode.POLYGON_OFFSET, 0, BRIGHT);
            stack.popPose();
        }
        stack.popPose();
    }
    *///?}
    //? if >=1.21.5 && <1.21.9 {
    /*@Override
    public void render(RideSignBlockEntity sign, float partial, PoseStack stack, MultiBufferSource buffers, int light,
            int overlay, Vec3 camera) {
        draw(sign, stack, buffers);
    }
    *///?}
    //? if <1.21.5 {
    /*@Override
    public void render(RideSignBlockEntity sign, float partial, PoseStack stack, MultiBufferSource buffers, int light,
            int overlay) {
        draw(sign, stack, buffers);
    }
    *///?}
}
