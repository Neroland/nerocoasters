package za.co.neroland.nerocoasters.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if <1.21 {
/*import org.spongepowered.asm.mixin.injection.At;
*///?}
//? if >=1.20.5 <1.21 {
/*import org.spongepowered.asm.mixin.injection.Redirect;
*///?}
//? if <1.20.5 {
/*import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

import net.minecraft.client.renderer.GameRenderer;

//? if <1.21 {
/*import za.co.neroland.nerocoasters.client.RideCamera;
*///?}

/**
 * The roll of a rider's view. Before 1.21 the world is turned by the camera's yaw and pitch alone, so the roll is added
 * here; from 1.21 the camera's whole rotation is used and this mixin is empty.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    //? if >=1.20.5 <1.21 {
    /*@Redirect(method = "renderLevel(FJ)V", require = 0, at = @At(value = "INVOKE",
            target = "Lorg/joml/Matrix4f;rotationXYZ(FFF)Lorg/joml/Matrix4f;", remap = false))
    private org.joml.Matrix4f nerocoasters$roll(org.joml.Matrix4f matrix, float x, float y, float z) {
        return matrix.rotationXYZ(x, y, z).rotateLocalZ((float) -Math.toRadians(RideCamera.roll()));
    }
    *///?}

    //? if <1.20.5 {
    /*@Inject(method = "renderLevel(FJLcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;getXRot()F", ordinal = 0))
    private void nerocoasters$roll(float partialTick, long finishNanoTime,
            com.mojang.blaze3d.vertex.PoseStack poseStack, CallbackInfo ci) {
        if (RideCamera.roll() != 0) {
            poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-RideCamera.roll()));
        }
    }
    *///?}
}
