package za.co.neroland.nerocoasters.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.economy.Business;
import za.co.neroland.nerolandcore.economy.BusinessProvider;
import za.co.neroland.nerolandcore.economy.Businesses;
import za.co.neroland.nerolandcore.economy.Currency;
import za.co.neroland.nerolandcore.economy.CurrencyApi;
import za.co.neroland.nerolandcore.economy.CurrencyProvider;

import za.co.neroland.nerocoasters.block.RideSignBlockEntity;
import za.co.neroland.nerocoasters.block.RideSpeakerBlock;
import za.co.neroland.nerocoasters.block.ShowLightBlock;
import za.co.neroland.nerocoasters.block.TrackEyeBlockEntity;
import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.progression.CoasterMilestones;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.Guide;
import za.co.neroland.nerocoasters.ride.Photo;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.server.Boarding;
import za.co.neroland.nerocoasters.server.PhotoBook;
import za.co.neroland.nerocoasters.server.TrackWork;

/** The park around a ride: gates and tickets, sensors and cameras, animals that ride, and show effects. */
final class ParkTests {

    private static final int PRICE = 25;

    private ParkTests() {
    }

    /** Credits for this test alone. */
    private static final class Bank implements CurrencyProvider {

        private final Map<UUID, Long> balances = new HashMap<>();

        @Override
        public long getBalance(UUID player, Currency currency) {
            return balances.getOrDefault(player, 0L);
        }

        @Override
        public boolean deposit(UUID player, Currency currency, long amount) {
            balances.merge(player, amount, Long::sum);
            return true;
        }

        @Override
        public boolean withdraw(UUID player, Currency currency, long amount) {
            if (getBalance(player, currency) < amount) {
                return false;
            }
            balances.merge(player, -amount, Long::sum);
            return true;
        }

        @Override
        public void forgetPlayer(UUID player) {
            balances.remove(player);
        }
    }

    /** Everyone may collect for one company. */
    private static final class OneCompany implements BusinessProvider {

        static final String NAME = "Skyline Parks";
        static final UUID ACCOUNT = new UUID(7, 8);
        private static final Business COMPANY = new Business(ACCOUNT, NAME);

        @Override
        public List<Business> of(UUID player) {
            return List.of(COMPANY);
        }

        @Override
        public Optional<Business> find(UUID account) {
            return ACCOUNT.equals(account) ? Optional.of(COMPANY) : Optional.empty();
        }
    }

    private static boolean on(BuiltRide built, BlockPos pos) {
        return built.level.getBlockState(pos).getValue(BlockStateProperties.POWERED);
    }

    private static boolean open(BuiltRide built, BlockPos pos) {
        return built.level.getBlockState(pos).getValue(BlockStateProperties.OPEN);
    }

    /** A platform beside the train, on both sides of it. */
    private static void platform(BuiltRide built) {
        for (BlockPos pos : BlockPos.betweenClosed(built.origin.offset(-4, 0, 1), built.origin.offset(20, 0, 7))) {
            if (built.level.getBlockState(pos).isAir()) {
                built.level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            }
        }
    }

    /** A guest pays when the train leaves, rides once and is set down; the gates let nobody through the wrong way. */
    static void ticketsAndGates(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper);
        CurrencyProvider before = CurrencyApi.provider();
        Bank bank = new Bank();
        ServerPlayer guest = helper.makeMockServerPlayerInLevel();
        guest.setGameMode(GameType.SURVIVAL);
        UUID id = guest.getUUID();
        BlockPos in = built.origin.offset(1, 1, 11);
        BlockPos out = built.origin.offset(9, 1, 11);
        BlockState front = ModBlocks.ENTRANCE_GATE.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);
        Mob[] pig = new Mob[1];
        new Steps(helper, () -> {
            CurrencyApi.setProvider(before);
            helper.getLevel().getServer().getPlayerList().remove(guest);
            built.clear();
        }).now(built::layTrack).now(built::placeMachines).then(built::addCars)
                .then(() -> built.run().ready() && built.run().energy() > 2000).now(() -> {
            platform(built);
            CurrencyApi.setProvider(bank);
            bank.balances.put(id, PRICE + 5L);
            RideStore.get(built.level).setPark(built.ride(), built.ride().park().withPrice(PRICE));
            built.level.setBlockAndUpdate(in, front);
            built.level.setBlockAndUpdate(out, ModBlocks.EXIT_GATE.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
            guest.snapTo(in.getX() + 0.5, in.getY(), in.getZ() + 1.5, 180, 0);
            built.use(guest, out);
            built.check(!open(built, out), "the exit is no way in");
            built.check(!built.level.getBlockState(in).getCollisionShape(built.level, in).isEmpty(), "the gate is shut");
            built.car().interact(guest, InteractionHand.MAIN_HAND, Vec3.ZERO);
            built.check(!guest.isPassenger() && !open(built, in), "the first click only shows the price");
            built.use(guest, in);
            built.check(open(built, in), "the second click takes the ticket");
            built.check(built.level.getBlockState(in).getCollisionShape(built.level, in).isEmpty(), "the gate is open");
            built.check(bank.balances.get(id) == PRICE + 5L, "nobody pays before the train leaves");
            pig[0] = pig(built, Vec3.atBottomCenterOf(out).add(0, 0, -0.8));
        }).then(() -> {
            pig[0].snapTo(out.getX() + 0.5, out.getY(), out.getZ() - 0.3);
            return open(built, out);
        }).now(() -> pig[0].discard()).then(() -> !open(built, in) && !open(built, out)).now(() -> {
            built.car().interact(guest, InteractionHand.MAIN_HAND, Vec3.ZERO);
            built.check(guest.getVehicle() instanceof CarEntity, "a guest with a ticket may sit down");
            built.press(DeskMenu.BUTTON_SEND);
            built.check(bank.balances.get(id) == 5, "the guest pays when the train leaves");
            built.check(bank.balances.get(built.player.getUUID()) == PRICE, "the owner is paid");
            built.check(built.ride().park().takings() == PRICE, "the takings were not counted");
            built.check(built.ride().park().guests() == 1 && built.ride().park().runs() == 1, "one guest was counted");
            built.check(built.reached(built.player, CoasterMilestones.FIRST_TICKET_SOLD), "a ticket was sold");
            built.check(built.reached(built.player, CoasterMilestones.FIRST_RIDE_BUILT), "a ride was built");
            built.check(!built.reached(guest, CoasterMilestones.FIRST_RIDE), "the ride is not over");
        }).then(() -> built.state() == TrainState.BOARDING).now(() -> {
            built.check(!guest.isPassenger(), "the ticket was for one round");
            built.check(built.reached(guest, CoasterMilestones.FIRST_RIDE), "the guest rode");
            built.check(!built.reached(guest, CoasterMilestones.FIRST_INVERSION), "nothing turned them over");
            built.car().interact(guest, InteractionHand.MAIN_HAND, Vec3.ZERO);
            built.car().interact(guest, InteractionHand.MAIN_HAND, Vec3.ZERO);
            built.check(!guest.isPassenger(), "who cannot pay does not ride");
            built.board();
            built.check(bank.balances.get(built.player.getUUID()) == PRICE, "the owner rides for free");
        }).start();
    }

    /** Track, supports and a standing train stop who walks; a click on the station finds a seat; sneaking gets off. */
    static void solidAndEasyToBoard(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper);
        ServerPlayer guest = helper.makeMockServerPlayerInLevel();
        guest.setGameMode(GameType.SURVIVAL);
        BlockPos node = Ride.at(built.plan.get(0));
        BlockPos pillar = built.origin.offset(4, 1, 12);
        new Steps(helper, () -> {
            helper.getLevel().getServer().getPlayerList().remove(guest);
            built.clear();
        }).now(built::layTrack).now(built::placeMachines).now(() -> {
            for (BlockPos at : BlockPos.betweenClosed(built.origin, built.origin.offset(20, 3, 7))) {
                BlockState state = built.level.getBlockState(at);
                built.check(!ModBlocks.isTrack(state) || !state.getCollisionShape(built.level, at).isEmpty(),
                        "somebody can walk through the track at " + at);
            }
            built.level.setBlockAndUpdate(pillar, ModBlocks.STEEL_SUPPORT.get().defaultBlockState());
            built.check(!built.level.getBlockState(pillar).getCollisionShape(built.level, pillar).isEmpty(),
                    "somebody can walk through a support");
            guest.snapTo(built.origin.getX() + 10.5, built.origin.getY() + 1, built.origin.getZ() + 8.5, 180, 0);
        }).then(() -> built.run() != null && built.run().track() != null).now(() -> {
            built.check(guide(guest).state() == Guide.State.TROUBLE && guide(guest).status() == RideStatus.NO_CARS
                    && !guide(guest).runs(), "a guest hears why nothing runs: " + guide(guest));
        }).then(built::addCars).then(() -> built.run().ready() && built.run().energy() > 2000).now(() -> {
            BlockPos rail = RideStore.get(built.level).pieces(built.ride()).iterator().next();
            built.check(!guest.gameMode.destroyBlock(node) && !guest.gameMode.destroyBlock(rail)
                    && ModBlocks.isTrack(built.level.getBlockState(rail)) && built.ride().broken().isEmpty(),
                    "a guest took somebody else's ride apart");
            platform(built);
            AABB car = built.car().getBoundingBox();
            built.check(!built.level.noCollision(guest, new AABB(car.getCenter(), car.getCenter()).inflate(0.2)),
                    "somebody can walk through a standing train");
            Vec3 from = new Vec3(car.getCenter().x, built.origin.getY() + 1, car.maxZ + 1.2);
            guest.snapTo(from.x, from.y, from.z, 180, 0);
            guest.move(MoverType.SELF, new Vec3(0, 0, -4));
            built.check(guest.getZ() > car.getCenter().z, "the train did not stop the guest");
            built.check(guide(guest).state() == Guide.State.GET_ON && !guide(guest).seated(),
                    "the guest is told to get on: " + guide(guest));
            built.use(guest, node);
            built.check(guest.getVehicle() instanceof CarEntity, "a click on the station finds a seat");
            built.check(guide(guest).state() == Guide.State.LEAVES && guide(guest).seconds() > 0
                    && guide(guest).seated(), "the guest is told when it leaves: " + guide(guest));
            guest.stopRiding();
            built.check(built.level.noBlockCollision(guest, guest.getBoundingBox()), "the guest is set down in the open");
            built.check(guest.getZ() > built.origin.getZ() || guest.onGround(), "the guest left the ride");
            RideStore.get(built.level).setOpen(built.ride(), false);
            built.check(guide(guest).status() == RideStatus.CLOSED, "a closed ride says so: " + guide(guest));
            built.use(guest, node);
            built.check(!guest.isPassenger(), "nobody sits down on a closed ride");
            built.use(built.player, node);
            built.check(!built.player.isPassenger(), "whoever built it gets the settings of the node");
            built.player.closeContainer();
            RideStore.get(built.level).setOpen(built.ride(), true);
            built.board();
            built.check(built.run().send(), "the train did not leave");
        }).then(() -> !built.run().boarding(built.car())).now(() -> {
            Guide away = guide(guest);
            built.check(away.state() == Guide.State.BACK, "the guest is told when it is back: " + away);
            built.use(guest, node);
            built.check(!guest.isPassenger(), "nobody gets on a train that is away");
            guest.snapTo(built.origin.getX() + 10.5, built.origin.getY() + 1, built.origin.getZ() + 40.5, 180, 0);
            built.check(guide(guest).state() == Guide.State.NONE, "far from the station nothing is said");
        }).start();
    }

    private static Guide guide(ServerPlayer guest) {
        return Boarding.guide(guest);
    }

    /** A passing train switches the sensor and sets off the camera, and its rider gets one photo. */
    static void sensorCameraAndSign(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper);
        BlockPos sensor = built.origin.offset(24, 1, 6);
        BlockPos camera = built.origin.offset(26, 1, 7);
        BlockPos sign = built.origin.offset(1, 1, 10);
        int[] seen = new int[3];
        built.steps().now(() -> {
            built.level.setBlockAndUpdate(sensor, ModBlocks.TRACK_SENSOR.get().defaultBlockState());
            built.level.setBlockAndUpdate(camera, ModBlocks.RIDE_CAMERA.get().defaultBlockState());
            built.level.setBlockAndUpdate(sign, ModBlocks.RIDE_SIGN.get().defaultBlockState());
            RideStore.get(built.level).setName(built.ride(), "Comet");
            built.board();
            built.car().setArms(built.player, true);
            built.check(built.run().send(), "the train did not leave");
            built.check(!on(built, sensor) && !on(built, camera), "nothing passed yet");
        }).then(() -> {
            seen[0] += on(built, sensor) ? 1 : 0;
            seen[1] += on(built, camera) ? 1 : 0;
            if (built.level.getBlockEntity(sensor) instanceof TrackEyeBlockEntity eye) {
                seen[2] = Math.max(seen[2], eye.comparator());
                built.check(eye.comparator() > 0 == on(built, sensor), "the comparator follows the sensor");
            }
            return built.front().y > 12;
        }).now(() -> {
            built.check(seen[0] > 0 && seen[2] > 0, "the sensor missed the train");
            built.check(seen[1] >= 3 && seen[1] <= 5, "one short flash, not " + seen[1] + " ticks");
            List<Photo> photos = PhotoBook.of(built.player);
            built.check(photos.size() == 1, "one photo, not " + photos.size());
            Photo photo = photos.get(0);
            built.check(photo.arms() == 1 && photo.taken() == 1 && photo.speed() > 0 && photo.name().isEmpty()
                    && photo.ride().equals("Comet"), "a wrong photo: " + photo);
            built.check(PhotoBook.take(built.player, 0, false) && built.held(ModItems.RIDE_PHOTO.get()) == 1,
                    "the photo did not come out");
            built.check(!PhotoBook.take(built.player, 0, false), "a photo is taken once");
            built.check(built.reached(built.player, CoasterMilestones.FIRST_PHOTO), "a photo was taken");
        }).then(() -> !on(built, sensor) && !on(built, camera)).then(() -> {
            RideSignBlockEntity.Shown shown = ((RideSignBlockEntity) built.level.getBlockEntity(sign)).shown();
            return shown != null && shown.name().equals("Comet") && shown.excitement() > 0 && shown.price() == 0
                    && shown.waitSeconds() > 0 && shown.status() == RideStatus.RUNNING;
        }).start();
    }

    /** A pig on a leash and a villager who came by itself go round, get off and are never lost. */
    static void animalsRide(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper);
        Mob[] mobs = new Mob[2];
        CompoundTag[] saved = new CompoundTag[1];
        Vec3 beside = Vec3.atBottomCenterOf(built.origin.offset(4, 1, 10));
        built.steps().now(() -> {
            platform(built);
            RideStore.get(built.level).setPark(built.ride(), built.ride().park().withMobs(true));
            mobs[0] = pig(built, beside);
            mobs[0].setLeashedTo(built.player, true);
            built.car().interact(built.player, InteractionHand.MAIN_HAND, Vec3.ZERO);
            built.check(mobs[0].getVehicle() instanceof CarEntity && !built.player.isPassenger(), "the pig goes first");
            built.check(!mobs[0].isLeashed(), "the leash comes off");
            mobs[1] = EntityTypes.VILLAGER.create(built.level, EntitySpawnReason.COMMAND);
            mobs[1].snapTo(beside.x + 3, beside.y, beside.z);
            built.level.addFreshEntity(mobs[1]);
        }).then(() -> mobs[1].isPassenger()).then(() -> built.front().y > 9).now(() -> {
            built.check(mobs[0].isPassenger() && mobs[1].isPassenger(), "nobody gets off on the way");
            built.check(built.run().riders() == 0, "animals are no guests");
        }).then(() -> built.state() == TrainState.BOARDING).now(() -> {
            for (Mob mob : mobs) {
                built.check(mob.isAlive() && !mob.isPassenger(), "they get off after a round");
                built.check(mob.position().distanceTo(beside) < 20, "set down far away at " + mob.position());
            }
            built.check(built.ride().park().guests() == 0 && built.ride().park().runs() == 0, "nobody was counted");
            mobs[1].discard();
            mobs[0].snapTo(beside);
            mobs[0].setLeashedTo(built.player, true);
        }).then(() -> {
            // Vanilla lets nobody get on again for the first three seconds.
            built.car().interact(built.player, InteractionHand.MAIN_HAND, Vec3.ZERO);
            built.check(!built.player.isPassenger(), "the click is for the pig");
            return mobs[0].isPassenger();
        }).now(() -> built.press(DeskMenu.BUTTON_SEND)).then(() -> built.front().y > 9).now(() -> {
            // What a save would hold, then the ride goes and later the save comes back.
            Entity car = mobs[0].getVehicle();
            built.check(car.shouldBeSaved(), "a car with an animal is saved");
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                    built.level.registryAccess());
            built.check(car.save(output), "the car did not save");
            saved[0] = output.buildResult();
            TrackWork.removeShow(built.level, built.ride());
        }).then(() -> !mobs[0].isPassenger()).now(() -> {
            built.check(mobs[0].isAlive() && mobs[0].position().distanceTo(beside) < 4,
                    "the pig is lost at " + mobs[0].position());
            mobs[0].discard();
            Entity car = EntityType.loadEntityRecursive(TagValueInput.create(ProblemReporter.DISCARDING,
                    built.level.registryAccess(), saved[0]), built.level, EntitySpawnReason.LOAD, EntityProcessor.NOP);
            mobs[0] = (Mob) car.getFirstPassenger();
            built.level.addFreshEntityWithPassengers(car);
        }).then(() -> !mobs[0].isPassenger()).now(() -> {
            built.check(mobs[0].isAlive() && mobs[0].position().distanceTo(beside) < 4,
                    "the saved pig is lost at " + mobs[0].position());
            mobs[0].discard();
        }).start();
    }

    /** Effects follow their signal, a dye paints the light and a click picks the next tune. */
    static void effectsFollowTheirSignal(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper);
        BlockPos fog = built.origin.offset(1, 1, 9);
        BlockPos light = built.origin.offset(4, 1, 9);
        BlockPos speaker = built.origin.offset(7, 1, 9);
        new Steps(helper, () -> built.level.getServer().getPlayerList().remove(built.player)).now(() -> {
            for (Map.Entry<BlockPos, Block> entry : Map.of(fog, ModBlocks.FOG_JET.get(), light,
                    ModBlocks.SHOW_LIGHT.get(), speaker, ModBlocks.RIDE_SPEAKER.get()).entrySet()) {
                BlockPos pos = entry.getKey();
                built.level.setBlockAndUpdate(pos, entry.getValue().defaultBlockState());
                built.check(!on(built, pos), "off without a signal");
                built.level.setBlockAndUpdate(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                built.check(on(built, pos), "on with a signal");
                built.level.setBlockAndUpdate(pos.north(), Blocks.AIR.defaultBlockState());
                built.check(!on(built, pos), "off again");
            }
            ItemStack dye = new ItemStack(Items.DYE.pick(DyeColor.RED), 2);
            built.use(dye, light);
            built.use(dye, light);
            built.check(built.level.getBlockState(light).getValue(ShowLightBlock.COLOR) == DyeColor.RED
                    && dye.getCount() == 1, "one dye paints the light");
            for (int i = 1; i <= 8; i++) {
                built.use(ItemStack.EMPTY, speaker);
                built.check(built.level.getBlockState(speaker).getValue(RideSpeakerBlock.TUNE) == i % 8, "the next tune");
            }
        }).start();
    }

    private static Mob pig(BuiltRide built, Vec3 at) {
        Mob pig = EntityTypes.PIG.create(built.level, EntitySpawnReason.COMMAND);
        pig.snapTo(at);
        built.level.addFreshEntity(pig);
        return pig;
    }

    /**
     * A guest pays the owner for a photo when they take it, at no more than it cost when it was shot; the next one pays the
     * company the owner has chosen on the desk.
     */
    static void paidPhoto(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper);
        CurrencyProvider before = CurrencyApi.provider();
        Bank bank = new Bank();
        ServerPlayer guest = helper.makeMockServerPlayerInLevel();
        guest.setGameMode(GameType.SURVIVAL);
        guest.snapTo(built.player.position());
        UUID id = guest.getUUID();
        UUID owner = built.player.getUUID();
        Vec3 atTheDesk = built.player.position();
        new Steps(helper, () -> {
            CurrencyApi.setProvider(before);
            Businesses.setProvider(null);
            helper.getLevel().getServer().getPlayerList().remove(guest);
            built.clear();
        }).now(built::layTrack).now(built::placeMachines).then(built::addCars)
                .then(() -> built.run().ready() && built.run().energy() > 2000).now(() -> {
            CurrencyApi.setProvider(bank);
            bank.balances.put(id, PRICE - 1L);
            built.level.setBlockAndUpdate(built.origin.offset(26, 1, 7), ModBlocks.RIDE_CAMERA.get().defaultBlockState());
            built.press(DeskMenu.photoPrice(10));
            built.press(DeskMenu.photoPrice(10));
            built.check(built.ride().park().photoPrice() == 20 && built.ride().park().price() == 0,
                    "the desk sets the price of a photo alone");
            RideStore.get(built.level).setPark(built.ride(), built.ride().park().withPhotoPrice(PRICE));
            built.board();
            built.car().interact(guest, InteractionHand.MAIN_HAND, Vec3.ZERO);
            built.check(guest.isPassenger(), "the ride itself is free");
            built.check(built.run().send(), "the train did not leave");
        }).then(() -> !PhotoBook.of(guest).isEmpty()).now(() -> {
            built.check(PhotoBook.price(guest, 0) == PRICE, "a photo costs " + PhotoBook.price(guest, 0));
            built.check(PhotoBook.price(built.player, 0) == 0, "the owner's photo is free");
            RideStore.get(built.level).setPark(built.ride(), built.ride().park().withPhotoPrice(PRICE * 2));
            built.check(PhotoBook.price(guest, 0) == PRICE, "the price went up after the photo");
            built.check(!PhotoBook.take(guest, 0, false) && PhotoBook.of(guest).size() == 1, "who cannot pay gets no photo");
            built.check(bank.balances.get(id) == PRICE - 1L && built.ride().park().takings() == 0, "nothing was paid");
            bank.balances.put(id, PRICE + 5L);
            built.check(PhotoBook.take(guest, 0, false), "the photo did not come out");
            built.check(guest.getInventory().countItem(ModItems.RIDE_PHOTO.get()) == 1, "the guest has no photo");
            built.check(bank.balances.get(id) == 5 && bank.balances.get(owner) == PRICE, "the owner is paid");
            built.check(built.ride().park().takings() == PRICE, "the takings were not counted");
            built.check(!PhotoBook.take(guest, 0, false) && bank.balances.get(id) == 5, "a photo is paid for once");
        }).then(() -> built.run().ready()).now(() -> {
            Businesses.setProvider(new OneCompany());
            built.player.stopRiding();
            built.player.snapTo(atTheDesk);
            built.press(DeskMenu.BUTTON_PAYEE);
            built.check(built.ride().park().company().equals(Optional.of(OneCompany.ACCOUNT)), "the company is not paid");
            bank.balances.put(id, PRICE * 2L);
            built.board();
            built.car().interact(guest, InteractionHand.MAIN_HAND, Vec3.ZERO);
            built.check(built.run().send(), "the second train did not leave");
        }).then(() -> !PhotoBook.of(guest).isEmpty()).now(() -> {
            built.check(PhotoBook.take(guest, 0, false), "the second photo did not come out");
            built.check(bank.balances.get(OneCompany.ACCOUNT) == PRICE * 2L && bank.balances.get(owner) == PRICE,
                    "the company should have been paid, not the owner");
        }).then(() -> built.run().ready()).now(() -> {
            built.player.stopRiding();
            built.player.snapTo(atTheDesk);
            built.press(DeskMenu.BUTTON_PAYEE);
            built.check(built.ride().park().company().isEmpty(), "the owner is paid again");
        }).start();
    }
}
