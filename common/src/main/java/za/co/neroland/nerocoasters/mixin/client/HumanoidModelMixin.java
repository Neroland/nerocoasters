package za.co.neroland.nerocoasters.mixin.client;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
//?} else {
/*import net.minecraft.world.entity.LivingEntity;
*///?}

import za.co.neroland.nerocoasters.client.RideCamera;

/** Holds the arms of a coaster rider up in the air while they want them there. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {

    @Shadow
    @Final
    public ModelPart rightArm;
    @Shadow
    @Final
    public ModelPart leftArm;

    //? if >=1.21.2 {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void nerocoasters$arms(HumanoidRenderState state, CallbackInfo ci) {
        RideCamera.Pose pose = ((RideCamera.Posed) state).nerocoasters$pose();
        if (pose != null && pose.arms()) {
            nerocoasters$raise(state.ageInTicks);
        }
    }
    //?} else {
    /*@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void nerocoasters$arms(LivingEntity entity, float walk, float speed, float age, float yaw, float pitch,
            CallbackInfo ci) {
        if (RideCamera.armsUp(entity)) {
            nerocoasters$raise(age);
        }
    }
    *///?}

    /** Up, a little apart, and never quite still. */
    @Unique
    private void nerocoasters$raise(float age) {
        float sway = (float) Math.sin(age * 0.35F) * 0.06F;
        rightArm.xRot = (float) Math.PI + sway;
        leftArm.xRot = (float) Math.PI - sway;
        rightArm.yRot = 0;
        leftArm.yRot = 0;
        rightArm.zRot = -0.25F + sway;
        leftArm.zRot = 0.25F + sway;
    }
}
