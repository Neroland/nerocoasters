package za.co.neroland.nerocoasters.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.server.PhotoBook;
import za.co.neroland.nerocoasters.server.Tickets;

/**
 * A player who leaves the server loses their tickets and photos, and a rider gets off at the station first. Vanilla saves a player with the vehicle they sit in and
 * where they are, which would bring them back in mid-air with a second copy of the car.
 */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {

    @Inject(method = "remove(Lnet/minecraft/server/level/ServerPlayer;)V", at = @At("HEAD"))
    private void nerocoasters$getOff(ServerPlayer player, CallbackInfo ci) {
        if (player.getVehicle() instanceof CarEntity) {
            player.stopRiding();
        }
        Tickets.forget(player.getUUID());
        PhotoBook.forget(player.getUUID());
    }
}
