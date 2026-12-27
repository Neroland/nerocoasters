package za.co.neroland.nerocoasters.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if <1.21.9 {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?}
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
//?}
//? if >=1.21.9 {
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?}
import net.minecraft.world.entity.LivingEntity;

import za.co.neroland.nerocoasters.client.RideCamera;
import za.co.neroland.nerocoasters.ride.CarPlaces;

/** Turns a rider with their coaster car, about their hips. Nobody else is touched. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    //? if >=1.21.2 {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;"
            + "Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void nerocoasters$pose(LivingEntity entity, LivingEntityRenderState state, float partialTick,
            CallbackInfo ci) {
        RideCamera.Pose pose = RideCamera.pose(entity, partialTick);
        ((RideCamera.Posed) state).nerocoasters$pose(pose);
        if (pose != null) {
            // The car's own turn does the rest: this is a body without one.
            state.bodyRot = 180;
            state.yRot = pose.head();
        }
    }
    //?}

    //? if >=1.21.9 {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0,
                    shift = At.Shift.AFTER))
    private void nerocoasters$sit(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera, CallbackInfo ci) {
        RideCamera.Pose pose = ((RideCamera.Posed) state).nerocoasters$pose();
        if (pose != null) {
            nerocoasters$turn(poseStack, pose, 180);
        }
    }
    //?} else if >=1.21.2 {
    /*@Inject(method = "render(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0,
                    shift = At.Shift.AFTER))
    private void nerocoasters$sit(LivingEntityRenderState state, PoseStack poseStack, MultiBufferSource buffers,
            int light, CallbackInfo ci) {
        RideCamera.Pose pose = ((RideCamera.Posed) state).nerocoasters$pose();
        if (pose != null) {
            nerocoasters$turn(poseStack, pose, 180);
        }
    }
    *///?} else {
    /*@Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0,
                    shift = At.Shift.AFTER))
    private void nerocoasters$sit(LivingEntity entity, float yaw, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light, CallbackInfo ci) {
        RideCamera.Pose pose = RideCamera.pose(entity, partialTick);
        if (pose != null) {
            nerocoasters$turn(poseStack, pose,
                    net.minecraft.util.Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot));
        }
    }
    *///?}

    /** Vanilla goes on to turn the body by 180 less {@code body}, which is taken out again here. */
    @Unique
    private static void nerocoasters$turn(PoseStack poseStack, RideCamera.Pose pose, float body) {
        poseStack.translate(pose.x(), pose.y(), pose.z());
        org.joml.Quaternionf turn = new org.joml.Quaternionf(pose.turn());
        //? if >=26.3 {
        poseStack.rotate(turn);
        //?} else {
        /*poseStack.mulPose(turn);
        *///?}
        poseStack.translate(0, -CarPlaces.HIP_ABOVE_FEET, 0);
        poseStack.rotateDegrees(Axis.YP, body - 180);
    }
}
