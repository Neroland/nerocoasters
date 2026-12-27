package za.co.neroland.nerocoasters.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.player.Player;

import za.co.neroland.nerocoasters.entity.CarEntity;

/** The lap bar: sneaking does not let a rider out of a car while the train is away from a station. */
@Mixin(Player.class)
public abstract class PlayerMixin {

    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void nerocoasters$lapBar(CallbackInfoReturnable<Boolean> cir) {
        if (((Player) (Object) this).getVehicle() instanceof CarEntity car && car.locked()) {
            cir.setReturnValue(false);
        }
    }
}
