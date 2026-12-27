package za.co.neroland.nerocoasters.network;

import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerocoasters.entity.CarEntity;

/** What a rider's client asks for. Everything is about the sender and the car they sit in, and nothing else. */
final class RiderIntents {

    private static final IntentLimit<ServerPlayer> ARMS = new IntentLimit<>(10);

    private RiderIntents() {
    }

    static void arms(RidePayloads.Arms arms, ServerPlayer sender) {
        if (ARMS.allows(sender, System.nanoTime()) && sender.getVehicle() instanceof CarEntity car) {
            car.setArms(sender, arms.up());
        }
    }
}
