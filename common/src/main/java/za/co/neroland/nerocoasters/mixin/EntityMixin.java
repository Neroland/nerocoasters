package za.co.neroland.nerocoasters.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;

import za.co.neroland.nerocoasters.entity.CarEntity;

/** Riders are carried through whatever somebody built in the way of their ride and do not suffocate in it. */
@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "isInWall", at = @At("HEAD"), cancellable = true)
    private void nerocoasters$carried(CallbackInfoReturnable<Boolean> cir) {
        if (((Entity) (Object) this).getVehicle() instanceof CarEntity) {
            cir.setReturnValue(false);
        }
    }
}
