package za.co.neroland.nerocoasters.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;

import za.co.neroland.nerocoasters.server.TrackWork;

/** Nobody takes somebody else's ride apart by hand. Vanilla sends the block back to a player whose break was refused. */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {

    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
    private void nerocoasters$keepRide(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!TrackWork.mayBreak(player, pos)) {
            cir.setReturnValue(false);
        }
    }
}
