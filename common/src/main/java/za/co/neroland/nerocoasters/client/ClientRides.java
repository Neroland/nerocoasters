package za.co.neroland.nerocoasters.client;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.client.mesh.RideLines;
import za.co.neroland.nerocoasters.client.screen.PhotoScreen;
import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.menu.DesignerMenu;
import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.network.ClientSink;
import za.co.neroland.nerocoasters.network.RidePayloads.CartSync;
import za.co.neroland.nerocoasters.network.RidePayloads.DeskInfo;
import za.co.neroland.nerocoasters.network.RidePayloads.FlatSync;
import za.co.neroland.nerocoasters.network.RidePayloads.GuideSync;
import za.co.neroland.nerocoasters.network.RidePayloads.PlanSync;
import za.co.neroland.nerocoasters.network.RidePayloads.PlanTest;
import za.co.neroland.nerocoasters.network.RidePayloads.PlanText;
import za.co.neroland.nerocoasters.network.RidePayloads.RideChange;
import za.co.neroland.nerocoasters.network.RidePayloads.RideFinished;
import za.co.neroland.nerocoasters.network.RidePayloads.RideForget;
import za.co.neroland.nerocoasters.network.RidePayloads.RideMusic;
import za.co.neroland.nerocoasters.network.RidePayloads.RideSync;
import za.co.neroland.nerocoasters.network.RidePayloads.SpeakerSong;
import za.co.neroland.nerocoasters.network.RidePayloads.TrafficSync;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.ride.CartState;
import za.co.neroland.nerocoasters.ride.Photo;
import za.co.neroland.nerocoasters.track.Vec;

/** The rides of the world this client is in. Memory only; everything here runs on the client's own thread. */
public final class ClientRides implements ClientSink {

    private static final Map<Integer, ClientRide> RIDES = new HashMap<>();
    private static final Map<Integer, ClientPlan> PLANS = new HashMap<>();
    /** Apart from the rides: a cart may be heard of before its ride. */
    private static final Map<Integer, ClientCart> CARTS = new HashMap<>();
    private static @Nullable ClientLevel level;

    private ClientRides() {
    }

    static void install() {
        ClientSink.Holder.install(new ClientRides());
        CarEntity.drive(ClientRides::place);
    }

    /** Every ride there is, for drawing. */
    public static Collection<ClientRide> rides() {
        return RIDES.values();
    }

    public static @Nullable ClientRide ride(int id) {
        return RIDES.get(id);
    }

    static Collection<ClientPlan> plans() {
        return PLANS.values();
    }

    static @Nullable ClientCart cart(int ride) {
        return CARTS.get(ride);
    }

    /** A ride as a line: its plan while there is one, else what stands; null while neither is known. */
    public static @Nullable RideLines lines(int id) {
        ClientPlan plan = PLANS.get(id);
        if (plan != null && plan.look().lines() != null) {
            return plan.look().lines();
        }
        ClientRide ride = RIDES.get(id);
        return ride == null ? null : ride.lines();
    }

    @Override
    public void ride(RideSync sync) {
        settle();
        ClientRide ride = RIDES.get(sync.id());
        if (ride == null) {
            RIDES.put(sync.id(), new ClientRide(sync, eye()));
        } else {
            BuildEffects.laid(ride.sync(), sync, CARTS.get(sync.id()));
            ride.take(sync, eye());
        }
    }

    /** Of a ride this client does not know: the server sends all of it to whoever comes near. */
    @Override
    public void change(RideChange change) {
        settle();
        ClientRide ride = RIDES.get(change.id());
        if (ride != null) {
            ride(ride.sync().after(change.change()));
        }
    }

    @Override
    public void traffic(TrafficSync sync) {
        settle();
        ClientRide ride = RIDES.get(sync.id());
        if (ride != null) {
            ride.take(sync);
        }
    }

    @Override
    public void flat(FlatSync sync) {
        settle();
        ClientRide ride = RIDES.get(sync.id());
        if (ride != null) {
            ride.take(sync);
        }
    }

    @Override
    public void music(RideMusic sync) {
        settle();
        ClientRide ride = RIDES.get(sync.id());
        if (ride != null) {
            ride.take(sync.music());
        }
    }

    @Override
    public void speaker(SpeakerSong sync) {
        ShowEffects.song(sync.pos(), sync.song());
    }

    @Override
    public void forget(RideForget forget) {
        settle();
        RIDES.remove(forget.id());
        PLANS.remove(forget.id());
        CARTS.remove(forget.id());
    }

    @Override
    public void plan(PlanSync sync) {
        settle();
        ClientPlan plan = PLANS.get(sync.id());
        if (sync.nodes().isEmpty()) {
            PLANS.remove(sync.id());
        } else if (plan == null) {
            PLANS.put(sync.id(), new ClientPlan(sync, eye()));
        } else {
            plan.take(sync, eye());
        }
    }

    @Override
    public void test(PlanTest test) {
        settle();
        ClientPlan plan = PLANS.get(test.id());
        if (plan != null) {
            plan.test();
        }
    }

    @Override
    public void cart(CartSync sync) {
        settle();
        ClientCart cart = CARTS.get(sync.id());
        if (sync.state() == CartState.NONE) {
            CARTS.remove(sync.id());
        } else if (cart == null) {
            CARTS.put(sync.id(), new ClientCart(sync));
        } else {
            cart.take(sync);
        }
    }

    @Override
    public void finished(RideFinished ride) {
        settle();
        Fireworks.start(ride.id());
    }

    @Override
    public void photo(Photo photo) {
        PhotoScreen.open(photo);
    }

    @Override
    public void code(PlanText text) {
        if (Minecraft.getInstance().player != null
                && Minecraft.getInstance().player.containerMenu instanceof DesignerMenu designer) {
            designer.told(text.code());
        }
    }

    @Override
    public void desk(DeskInfo info) {
        if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.containerMenu instanceof DeskMenu desk
                && desk.containerId == info.menu()) {
            desk.told(info);
        }
    }

    @Override
    public void guide(GuideSync guide) {
        settle();
        BoardingHud.told(guide.guide());
    }

    /** At the end of a client tick. */
    static void tick() {
        settle();
        for (ClientRide ride : RIDES.values()) {
            ride.tick();
        }
        for (ClientPlan plan : PLANS.values()) {
            plan.tick();
        }
        for (ClientCart cart : CARTS.values()) {
            cart.tick();
        }
        Fireworks.tick(Minecraft.getInstance());
    }

    /** Forgets everything when the world is another one, or none. */
    private static void settle() {
        ClientLevel now = Minecraft.getInstance().level;
        if (now != level) {
            level = now;
            RIDES.clear();
            PLANS.clear();
            CARTS.clear();
            Fireworks.clear();
            BoardingHud.clear();
        }
    }

    private static Vec eye() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return Vec.ZERO;
        }
        Vec3 at = minecraft.player.position();
        return new Vec(at.x, at.y, at.z);
    }

    /** Puts {@code car} on its ride, and the local player out of its way; the server does that for mobs. */
    private static void place(CarEntity car) {
        put(car);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && !player.isSpectator() && !player.getAbilities().flying) {
            car.makeWay(player);
        }
    }

    private static void put(CarEntity car) {
        ClientRide ride = RIDES.get(car.ride());
        if (ride == null) {
            return;
        }
        ride.advance();
        ClientFlat flat = ride.flat();
        if (flat != null) {
            car.put(flat.places(car.index()), flat.before(), flat.now());
            return;
        }
        ClientTrain train = ride.train(car.train());
        CarPlaces places = train == null ? null : train.places();
        if (places != null) {
            car.put(places, train.carBefore(car.index()), train.car(car.index()));
        }
    }
}
