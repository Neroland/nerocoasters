package za.co.neroland.nerocoasters.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import za.co.neroland.nerocoasters.client.RideCamera;
//?}
//? if <1.21.2 {
/*import net.minecraft.client.renderer.entity.LivingEntityRenderer;
*///?}

/**
 * Carries a coaster rider's pose from the entity to its drawing ({@code LivingEntityRendererMixin}). Before 1.21.2
 * entities are drawn without a render state and this mixin is empty.
 */
//? if >=1.21.2 {
@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateMixin implements RideCamera.Posed {

    @Unique
    private RideCamera.@Nullable Pose nerocoasters$pose;

    @Override
    public RideCamera.@Nullable Pose nerocoasters$pose() {
        return nerocoasters$pose;
    }

    @Override
    public void nerocoasters$pose(RideCamera.@Nullable Pose pose) {
        nerocoasters$pose = pose;
    }
}
//?}
//? if <1.21.2 {
/*@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRenderStateMixin {
}
*///?}
