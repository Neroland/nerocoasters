package za.co.neroland.nerocoasters.mixin.client;

import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Camera;
//? if <1.21.11 {
/*import net.minecraft.world.level.BlockGetter;
*///?}
//? if >=1.21.11 <26.1 {
/*import net.minecraft.world.level.Level;
*///?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.client.RideCamera;

/**
 * The view out of a coaster car: it sits at the rider's eyes and turns with the car in every direction. Forge sets the
 * camera's angles once more after vanilla did, for its event; the ride's view is put back after that.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private float xRot;
    @Shadow
    private float yRot;
    @Shadow
    private boolean detached;
    @Shadow
    @Final
    private Quaternionf rotation;
    @Shadow
    @Final
    private Vector3f forwards;
    @Shadow
    @Final
    private Vector3f up;
    @Shadow
    @Final
    private Vector3f left;
    //? if >=26.1 {
    @Shadow
    private Entity entity;
    @Shadow
    private int matrixPropertiesDirty;
    //?}

    @Unique
    private RideCamera.@Nullable View nerocoasters$view;

    @Shadow
    protected abstract void setPosition(Vec3 pos);

    //? if >=26.1 {
    @Inject(method = "alignWithEntity(F)V", at = @At("HEAD"))
    private void nerocoasters$begin(float partialTick, CallbackInfo ci) {
        nerocoasters$view = null;
    }

    @Inject(method = "alignWithEntity(F)V", at = @At("TAIL"))
    private void nerocoasters$ride(float partialTick, CallbackInfo ci) {
        nerocoasters$sit(entity, partialTick);
    }
    //?} else if >=1.21.11 {
    /*@Inject(method = "setup(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;ZZF)V",
            at = @At("HEAD"))
    private void nerocoasters$begin(Level level, Entity entity, boolean detached, boolean mirrored, float partialTick,
            CallbackInfo ci) {
        nerocoasters$view = null;
    }

    @Inject(method = "setup(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;ZZF)V",
            at = @At("TAIL"))
    private void nerocoasters$ride(Level level, Entity entity, boolean detached, boolean mirrored, float partialTick,
            CallbackInfo ci) {
        nerocoasters$sit(entity, partialTick);
    }
    *///?} else {
    /*@Inject(method = "setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V",
            at = @At("HEAD"))
    private void nerocoasters$begin(BlockGetter level, Entity entity, boolean detached, boolean mirrored,
            float partialTick, CallbackInfo ci) {
        nerocoasters$view = null;
    }

    @Inject(method = "setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V",
            at = @At("TAIL"))
    private void nerocoasters$ride(BlockGetter level, Entity entity, boolean detached, boolean mirrored,
            float partialTick, CallbackInfo ci) {
        nerocoasters$sit(entity, partialTick);
    }
    *///?}

    // Forge's own method, so it has no name to map and is not there on the other loaders.
    @Inject(method = "setRotation(FFF)V", at = @At("TAIL"), require = 0, remap = false)
    private void nerocoasters$keep(float yaw, float pitch, float roll, CallbackInfo ci) {
        if (nerocoasters$view != null) {
            nerocoasters$turn(nerocoasters$view);
        }
    }

    @Unique
    private void nerocoasters$sit(Entity rider, float partialTick) {
        RideCamera.View view = RideCamera.view(rider, detached, partialTick);
        if (view != null) {
            nerocoasters$view = view;
            setPosition(view.eye());
            nerocoasters$turn(view);
        }
    }

    @Unique
    private void nerocoasters$turn(RideCamera.View view) {
        xRot = view.angles().pitch();
        yRot = view.angles().yaw();
        rotation.set(view.turn());
        // Before 1.21 a camera's own rotation faces along z, not against it.
        if (RideCamera.FACING > 0) {
            rotation.rotateY((float) Math.PI);
        }
        rotation.transform(forwards.set(0, 0, RideCamera.FACING));
        rotation.transform(up.set(0, 1, 0));
        rotation.transform(left.set(RideCamera.FACING, 0, 0));
        //? if >=26.1 {
        matrixPropertiesDirty |= 3;
        //?}
    }
}
