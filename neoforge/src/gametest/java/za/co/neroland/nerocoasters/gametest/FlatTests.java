package za.co.neroland.nerocoasters.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.economy.Currency;
import za.co.neroland.nerolandcore.economy.CurrencyApi;
import za.co.neroland.nerolandcore.economy.CurrencyProvider;

import za.co.neroland.nerocoasters.block.PowerInletBlockEntity;
import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.progression.CoasterMilestones;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.Material;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.server.BuildRun;
import za.co.neroland.nerocoasters.server.FlatWork;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.server.TrackWork;
import za.co.neroland.nerocoasters.track.Vec;

/** The rides without a track: built from their base, ridden, held by a power cut, and taken down again. */
final class FlatTests {

    private static final Item SUPPORT = ModItems.supportOf(Material.STEEL);
    private static final int PRICE = 25;

    private FlatTests() {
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

    /** A flat ride on a stone floor, looking south, with a desk and power in front of it. */
    private static final class FlatRide {

        final BuiltRide built;
        final FlatKind kind;
        final BlockPos base;
        final BlockPos inlet;
        final BlockPos generator;

        FlatRide(GameTestHelper helper, FlatKind kind) {
            this.built = new BuiltRide(helper);
            this.kind = kind;
            this.base = built.origin.offset(4, 1, 30);
            this.inlet = base.offset(5, 0, 4);
            this.generator = inlet.east();
            for (BlockPos pos : BlockPos.betweenClosed(base.offset(-18, -1, -28), base.offset(18, -1, 8))) {
                built.level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            }
            built.player.snapTo(base.getX() + 0.5, base.getY(), base.getZ() + 3.5, 180.0F, 0.0F);
        }

        void place() {
            built.use(new ItemStack(ModBlocks.flatBase(kind).get()), base.below());
            built.check(built.level.getBlockState(base).is(ModBlocks.flatBase(kind).get()), "no base");
            built.check(ride() != null && built.player.getUUID().equals(ride().owner()), "the base started no ride");
            built.check(ride().broken().size() == frame().size() && !frame().isEmpty(), "nothing stands yet");
            built.use(new ItemStack(ModItems.CONTROL_DESK.get()), base.offset(3, -1, 4));
            built.use(new ItemStack(ModItems.POWER_INLET.get()), inlet.below());
            generator();
            // The test server has a view distance of 0: only who stands inside the box of a ride sees it.
            Vec corner = ride().flat().box()[0];
            built.player.snapTo(corner.x() + 0.3, corner.y(), corner.z() + 0.3, 180, 0);
        }

        void generator() {
            built.use(new ItemStack(ModItems.RIDE_GENERATOR.get()), generator.below());
            ((Container) built.level.getBlockEntity(generator)).setItem(0, new ItemStack(Items.COAL, 16));
        }

        void cutPower() {
            built.level.setBlockAndUpdate(generator, Blocks.AIR.defaultBlockState());
            PowerInletBlockEntity there = (PowerInletBlockEntity) built.level.getBlockEntity(inlet);
            there.take(there.stored());
        }

        Ride ride() {
            return RideStore.get(built.level).designedAt(base);
        }

        RideRun run() {
            return RideServer.runNow(built.level, ride());
        }

        List<BlockPos> frame() {
            return List.copyOf(RideStore.get(built.level).supports(ride()));
        }

        void dock() {
            built.use(new ItemStack(ModItems.BUILDER_CART.get()), base);
            built.check(ride().works().cart(), "the cart did not dock");
        }

        /** Puts {@code count} supports into the base, beside what is there. */
        void stock(int count) {
            Container into = (Container) built.level.getBlockEntity(base);
            int left = count;
            for (int i = 0; i < into.getContainerSize() && left > 0; i++) {
                if (into.getItem(i).isEmpty()) {
                    int some = Math.min(64, left);
                    into.setItem(i, new ItemStack(SUPPORT, some));
                    left -= some;
                }
            }
            built.check(left == 0, "the base is full");
        }

        int stocked() {
            return ((Container) built.level.getBlockEntity(base)).countItem(SUPPORT);
        }

        /** How many of {@code item} lie round the base. */
        int dropped(Item item) {
            return built.level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(12),
                    e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
        }

        boolean missing() {
            return run().build().halt() == BuildRun.Halt.MISSING;
        }

        void whole() {
            for (BlockPos pos : frame()) {
                built.check(built.level.getBlockState(pos).is(ModBlocks.support(Material.STEEL).get()),
                        "no support at " + pos);
            }
        }

        /** Built at once by a creative player, who then goes on in survival. */
        void finish() {
            place();
            built.player.setGameMode(GameType.CREATIVE);
            built.check(run().build().start(built.player, true), "the build did not start");
        }

        /** Whether it stands and there is power for it. */
        boolean runs() {
            if (!ride().broken().isEmpty() || ride().works().building() || run().energy() < 5000 || cabins().isEmpty()) {
                return false;
            }
            whole();
            built.player.setGameMode(GameType.SURVIVAL);
            RideStore.get(built.level).setOpen(ride(), true);
            return true;
        }

        List<CarEntity> cabins() {
            int id = ride().id();
            return built.level.getEntitiesOfClass(CarEntity.class, new AABB(base).inflate(40), car -> car.ride() == id);
        }

        CarEntity cabin() {
            return cabins().stream().filter(car -> car.index() == 0).findFirst().orElseThrow();
        }

        void board(ServerPlayer guest) {
            guest.snapTo(base.getX() + 0.5, base.getY(), base.getZ() + 2.5, 180, 0);
            cabin().interact(guest, InteractionHand.MAIN_HAND, Vec3.ZERO);
            built.check(guest.getVehicle() instanceof CarEntity, "the cabin takes no rider");
        }

        double height(Entity who) {
            return who.getY() - base.getY();
        }

        void grounded(Entity who) {
            built.check(!who.isPassenger(), "still in the cabin");
            built.check(Math.abs(height(who)) < 0.1, "set down at height " + height(who));
            built.check(built.level.noCollision(who), "set down inside a block");
        }

        Steps steps() {
            return steps(() -> { });
        }

        Steps steps(Runnable first) {
            return new Steps(built.helper, () -> {
                first.run();
                if (ride() != null) {
                    TrackWork.removeShow(built.level, ride());
                }
                built.level.getServer().getPlayerList().remove(built.player);
            });
        }
    }

    /** A docked cart builds the ride from parts; then its owner rides once and gets off on the ground. */
    private static void goesRound(GameTestHelper helper, FlatKind kind, double high, double far) {
        FlatRide flat = new FlatRide(helper, kind);
        double[] most = new double[2];
        int[] need = new int[1];
        flat.steps().now(() -> {
            flat.place();
            need[0] = flat.ride().broken().size();
            flat.stock(need[0]);
            flat.dock();
            flat.built.check(flat.run().build().start(flat.built.player, false), "the build did not start");
        }).then(flat::runs).now(() -> {
            flat.built.check(flat.stocked() == 0, "every support costs one part");
            flat.built.check(flat.cabins().size() == flat.ride().flat().cabins(), "a cabin is missing");
            flat.board(flat.built.player);
            flat.built.check(flat.run().riders() == 1, "one rider");
            flat.built.check(flat.run().send(), "it did not start");
        }).then(() -> {
            ServerPlayer player = flat.built.player;
            flat.built.check(player.isPassenger(), "the rider fell out");
            most[0] = Math.max(most[0], flat.height(player));
            most[1] = Math.max(most[1], Math.hypot(player.getX() - flat.base.getX(), player.getZ() - flat.base.getZ()));
            return most[0] > high && most[1] > far && flat.run().boarding(flat.cabin());
        }).now(() -> {
            flat.built.player.stopRiding();
            flat.grounded(flat.built.player);
            flat.built.check(flat.ride().park().guests() == 1, "one guest was counted");
            flat.built.check(flat.built.reached(flat.built.player, CoasterMilestones.rode(kind))
                    && flat.built.reached(flat.built.player, CoasterMilestones.CART_BUILT), "a milestone is missing");
        }).start();
    }

    static void skyWheel(GameTestHelper helper) {
        goesRound(helper, FlatKind.SKY_WHEEL, 13, 6);
    }

    static void dropTower(GameTestHelper helper) {
        goesRound(helper, FlatKind.DROP_TOWER, 14, 1);
    }

    static void starFlyer(GameTestHelper helper) {
        goesRound(helper, FlatKind.STAR_FLYER, 6, 8);
    }

    static void carousel(GameTestHelper helper) {
        goesRound(helper, FlatKind.CAROUSEL, 0.5, 6);
    }

    /** The cart waits for parts; another size asks for more or gives some back; breaking the base gives back all. */
    static void partsComeBack(GameTestHelper helper) {
        FlatRide flat = new FlatRide(helper, FlatKind.SKY_WHEEL);
        BuiltRide built = flat.built;
        int[] small = new int[1];
        int[] given = new int[1];
        flat.steps().now(() -> {
            flat.place();
            built.check(!flat.run().build().start(built.player, false), "nothing builds without a cart");
            small[0] = flat.ride().broken().size();
            given[0] = small[0] / 2;
            flat.stock(given[0]);
            flat.dock();
            built.check(flat.run().build().start(built.player, false), "the build did not start");
        }).then(flat::missing).now(() -> {
            built.check(flat.ride().broken().size() == small[0] - given[0], "it laid what it had");
            flat.stock(small[0] - given[0]);
            given[0] = small[0];
        }).then(flat::runs).now(() -> {
            built.check(FlatWork.size(built.level, flat.ride(), built.player, 1), "it did not grow");
            built.check(flat.frame().size() > small[0], "a bigger ride has a bigger frame");
        }).then(flat::missing).now(() -> {
            int more = flat.ride().broken().size();
            flat.stock(more);
            given[0] += more;
        }).then(flat::runs).now(() -> {
            built.check(flat.stocked() + flat.frame().size() == given[0], "a part was lost while it grew");
            built.check(FlatWork.size(built.level, flat.ride(), built.player, 0), "it did not shrink");
        }).then(() -> flat.ride().broken().isEmpty()).now(() -> {
            flat.whole();
            built.check(flat.stocked() + small[0] == given[0], "the parts did not come back into the base");
            List<BlockPos> stood = flat.frame();
            built.check(built.player.gameMode.destroyBlock(flat.base), "the base did not break");
            built.check(flat.ride() == null, "the ride is still there");
            for (BlockPos pos : stood) {
                built.check(built.level.getBlockState(pos).isAir(), "a support still stands at " + pos);
            }
            built.check(flat.dropped(SUPPORT) == given[0],
                    "of " + given[0] + " supports " + flat.dropped(SUPPORT) + " came back");
            built.check(flat.dropped(ModItems.BUILDER_CART.get()) == 1, "the cart should drop");
        }).start();
    }

    /** Without power the carriage stops on its way up and goes on later; without a base everybody is on the ground. */
    static void powerCut(GameTestHelper helper) {
        FlatRide flat = new FlatRide(helper, FlatKind.DROP_TOWER);
        BuiltRide built = flat.built;
        ServerPlayer guest = helper.makeMockServerPlayerInLevel();
        guest.setGameMode(GameType.SURVIVAL);
        Mob[] pig = new Mob[1];
        double[] held = new double[1];
        int[] ticks = new int[1];
        flat.steps(() -> built.level.getServer().getPlayerList().remove(guest)).now(flat::finish).then(flat::runs)
                .now(() -> {
            flat.board(built.player);
            flat.board(guest);
            built.check(flat.run().send(), "it did not start");
        }).then(() -> flat.height(guest) > 6).now(() -> {
            flat.cutPower();
            built.check(flat.run().busy() && !FlatWork.size(built.level, flat.ride(), built.player, 1), "nobody rebuilds it under its riders");
        }).then(() -> ++ticks[0] > 60).now(() -> {
            held[0] = guest.getY();
            built.check(flat.height(guest) > 6, "the carriage should stay up");
            built.check(flat.run().state() == TrainState.NO_POWER, "it should say it has no power");
        }).then(() -> ++ticks[0] > 160).now(() -> {
            built.check(guest.isPassenger() && guest.getY() == held[0], "the carriage should stand still");
            BlockPos head = BlockPos.containing(guest.getEyePosition());
            built.level.setBlockAndUpdate(head, Blocks.STONE.defaultBlockState());
            built.check(!guest.isInWall(), "a rider does not suffocate");
            built.level.setBlockAndUpdate(head, Blocks.AIR.defaultBlockState());
            built.player.stopRiding();
            flat.grounded(built.player);
            flat.generator();
        }).then(() -> flat.height(guest) > 14).then(() -> flat.run().boarding(flat.cabin())).now(() -> {
            guest.stopRiding();
            flat.grounded(guest);
            flat.board(guest);
            pig[0] = EntityTypes.PIG.create(built.level, EntitySpawnReason.COMMAND);
            pig[0].snapTo(Vec3.atBottomCenterOf(flat.base.offset(2, 0, 2)));
            built.level.addFreshEntity(pig[0]);
            built.check(pig[0].startRiding(flat.cabin()), "the pig did not get in");
            built.check(flat.run().send(), "it did not start again");
        }).then(() -> flat.height(guest) > 8).now(() -> {
            built.check(built.player.gameMode.destroyBlock(flat.base), "the base did not break");
        }).then(() -> !guest.isPassenger() && !pig[0].isPassenger()).now(() -> {
            flat.grounded(guest);
            built.check(pig[0].isAlive() && Math.abs(flat.height(pig[0])) < 0.1, "the pig was not set down");
            pig[0].discard();
        }).start();
    }

    /** A guest of the wheel pays once, when the cabin leaves the platform, and gets off when it is back. */
    static void wheelTicket(GameTestHelper helper) {
        FlatRide flat = new FlatRide(helper, FlatKind.SKY_WHEEL);
        BuiltRide built = flat.built;
        CurrencyProvider before = CurrencyApi.provider();
        Bank bank = new Bank();
        ServerPlayer guest = helper.makeMockServerPlayerInLevel();
        guest.setGameMode(GameType.SURVIVAL);
        UUID id = guest.getUUID();
        flat.steps(() -> {
            CurrencyApi.setProvider(before);
            built.level.getServer().getPlayerList().remove(guest);
        }).now(flat::finish).then(flat::runs).now(() -> {
            CurrencyApi.setProvider(bank);
            bank.balances.put(id, 3L * PRICE);
            RideStore.get(built.level).setPark(flat.ride(), flat.ride().park().withPrice(PRICE));
            guest.snapTo(flat.base.getX() + 0.5, flat.base.getY(), flat.base.getZ() + 2.5, 180, 0);
            flat.cabin().interact(guest, InteractionHand.MAIN_HAND, Vec3.ZERO);
            built.check(!guest.isPassenger(), "the first click only shows the price");
            flat.board(guest);
        }).then(() -> {
            boolean paid = bank.balances.get(id) < 3L * PRICE;
            built.check(paid != flat.run().boarding(flat.cabin()), "the guest pays when the cabin leaves the platform");
            return paid;
        }).then(() -> {
            built.check(bank.balances.get(id) == 2L * PRICE, "the guest pays once");
            return flat.height(guest) > 13;
        }).then(() -> !guest.isPassenger()).now(() -> {
            flat.grounded(guest);
            built.check(bank.balances.get(id) == 2L * PRICE, "the guest pays once");
            built.check(bank.balances.get(built.player.getUUID()) == PRICE, "the owner is paid");
            built.check(flat.ride().park().guests() == 1 && flat.ride().park().runs() == 1, "one guest was counted");
        }).start();
    }
}
