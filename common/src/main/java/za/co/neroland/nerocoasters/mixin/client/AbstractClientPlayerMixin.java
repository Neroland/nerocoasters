package za.co.neroland.nerocoasters.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;

import za.co.neroland.nerocoasters.client.RideHud;

/** Widens the view of a coaster rider with the speed, as much as Minecraft's own "FOV Effects" setting allows. */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {

    //? if >=1.21.2 {
    @Inject(method = "getFieldOfViewModifier(ZF)F", at = @At("RETURN"), cancellable = true)
    private void nerocoasters$wider(boolean firstPerson, float effects, CallbackInfoReturnable<Float> cir) {
    //?} else {
    /*@Inject(method = "getFieldOfViewModifier()F", at = @At("RETURN"), cancellable = true)
    private void nerocoasters$wider(CallbackInfoReturnable<Float> cir) {
        float effects = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
    *///?}
        if ((Object) this == Minecraft.getInstance().player) {
            float wider = RideHud.wider();
            if (wider != 1) {
                cir.setReturnValue(cir.getReturnValueF() * (1 + (wider - 1) * effects));
            }
        }
    }
}
