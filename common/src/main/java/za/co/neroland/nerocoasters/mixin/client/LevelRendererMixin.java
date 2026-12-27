package za.co.neroland.nerocoasters.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.LevelRenderer;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
//?}
//? if <26.2 {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
//? if >=1.21.9 <26.2 {
/*import net.minecraft.client.renderer.SubmitNodeStorage;
*///?}

import za.co.neroland.nerocoasters.client.RideRenderer;

/**
 * Draws the rides. {@code submitFeatures} is where the level's entities and block entities are submitted each frame; one
 * injection serves all three loaders. Before 26.2 the rides go in with the block entities ({@code submitBlockEntities}),
 * on 1.21.8 and older they are drawn into the level's buffers at the head of {@code renderBlockEntities}, and before
 * 1.21.2 where the one {@code renderLevel} starts its block entities.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    //? if >=26.2 {
    @Inject(method = "submitFeatures(Lnet/minecraft/client/renderer/state/level/LevelRenderState;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;Z)V", at = @At("HEAD"))
    private void nerocoasters$submitRides(LevelRenderState levelRenderState, SubmitNodeCollector submitNodeCollector,
            boolean renderOutline, CallbackInfo ci) {
        RideRenderer.submit(levelRenderState, submitNodeCollector);
    }
    //?} else if >=1.21.9 {
    /*@Inject(method = "submitBlockEntities(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/state/level/LevelRenderState;"
            + "Lnet/minecraft/client/renderer/SubmitNodeStorage;)V", at = @At("HEAD"))
    private void nerocoasters$submitRides(PoseStack poseStack, LevelRenderState levelRenderState,
            SubmitNodeStorage submitNodeStorage, CallbackInfo ci) {
        RideRenderer.submit(levelRenderState, submitNodeStorage);
    }
    *///?} else if >=1.21.2 {
    /*// Forge gives both methods one more parameter, and its renderBlockEntities returns whether anything glows. One
    // injection of each group finds its target on every loader, and the group fails loudly when neither does.
    @org.spongepowered.asm.mixin.injection.Group(name = "nerocoasters$rides", min = 1, max = 1)
    @Inject(method = "renderBlockEntities(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/Camera;F)V",
            at = @At("HEAD"), require = 0)
    private void nerocoasters$renderRides(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource,
            MultiBufferSource.BufferSource crumblingBufferSource, net.minecraft.client.Camera camera,
            float partialTick, CallbackInfo ci) {
        RideRenderer.render(poseStack, bufferSource, camera, partialTick);
    }

    @org.spongepowered.asm.mixin.injection.Group(name = "nerocoasters$rides", min = 1, max = 1)
    @Inject(method = "renderBlockEntities(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/Camera;F"
            + "Lnet/minecraft/client/renderer/culling/Frustum;)Z",
            at = @At("HEAD"), require = 0)
    private void nerocoasters$renderRidesOnForge(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource,
            MultiBufferSource.BufferSource crumblingBufferSource, net.minecraft.client.Camera camera,
            float partialTick, net.minecraft.client.renderer.culling.Frustum frustum,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        RideRenderer.render(poseStack, bufferSource, camera, partialTick);
    }
    *///?} else {
    /*@org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private net.minecraft.client.renderer.RenderBuffers renderBuffers;
    *///?}

    // Before 1.21.2 renderLevel draws everything inline: the rides go in where the block entities start. Separate
    // blocks rather than nested ones: Stonecutter does not open a branch that holds a nested condition.
    //? if >=1.21 <1.21.2 {
    /*@Inject(method = "renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;"
            + "Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;"
            + "Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
            at = @At(value = "INVOKE_STRING",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
                    args = "ldc=blockentities"))
    private void nerocoasters$renderRides(net.minecraft.client.DeltaTracker deltaTracker, boolean renderBlockOutline,
            net.minecraft.client.Camera camera, net.minecraft.client.renderer.GameRenderer gameRenderer,
            net.minecraft.client.renderer.LightTexture lightTexture, org.joml.Matrix4f frustumMatrix,
            org.joml.Matrix4f projectionMatrix, CallbackInfo ci) {
        RideRenderer.render(new PoseStack(), this.renderBuffers.bufferSource(), camera,
                deltaTracker.getGameTimeDeltaPartialTick(false));
    }
    *///?} else if >=1.20.5 <1.21 {
    /*// 1.20.5 and 1.20.6: the frame's partial tick is a float, the pose a matrix.
    @Inject(method = "renderLevel(FJZLnet/minecraft/client/Camera;"
            + "Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;"
            + "Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
            at = @At(value = "INVOKE_STRING",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
                    args = "ldc=blockentities"))
    private void nerocoasters$renderRides(float partialTick, long finishNanoTime, boolean renderBlockOutline,
            net.minecraft.client.Camera camera, net.minecraft.client.renderer.GameRenderer gameRenderer,
            net.minecraft.client.renderer.LightTexture lightTexture, org.joml.Matrix4f frustumMatrix,
            org.joml.Matrix4f projectionMatrix, CallbackInfo ci) {
        RideRenderer.render(new PoseStack(), this.renderBuffers.bufferSource(), camera, partialTick);
    }
    *///?} else if <1.20.5 {
    /*// 1.20.4 and older: the frame starts from a PoseStack that already holds the camera's rotation.
    @Inject(method = "renderLevel(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;"
            + "Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;"
            + "Lorg/joml/Matrix4f;)V",
            at = @At(value = "INVOKE_STRING",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
                    args = "ldc=blockentities"))
    private void nerocoasters$renderRides(PoseStack poseStack, float partialTick, long finishNanoTime,
            boolean renderBlockOutline, net.minecraft.client.Camera camera,
            net.minecraft.client.renderer.GameRenderer gameRenderer,
            net.minecraft.client.renderer.LightTexture lightTexture, org.joml.Matrix4f projectionMatrix,
            CallbackInfo ci) {
        RideRenderer.render(poseStack, this.renderBuffers.bufferSource(), camera, partialTick);
    }
    *///?}
}
