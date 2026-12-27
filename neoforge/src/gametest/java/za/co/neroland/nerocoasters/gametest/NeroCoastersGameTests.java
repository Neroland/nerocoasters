package za.co.neroland.nerocoasters.gametest;

import java.util.function.Consumer;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Development-only server GameTests (NeoForge 26.4.1). Each test function has a {@code test_instance} file of the same
 * name. Run with {@code gradlew :neoforge:26.4.1:runGameTestServer}.
 */
@Mod(NeroCoastersGameTests.MOD_ID)
public final class NeroCoastersGameTests {

    public static final String MOD_ID = "nerocoasters_gametest";

    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, MOD_ID);

    /** What the mod reads of NeroNotes, by its ids, so that nothing here needs NeroNotes. */
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("neronotes");
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, "neronotes");
    static final DeferredItem<Item> DISK = ITEMS.registerSimpleItem("custom_disk");
    static final DeferredHolder<DataComponentType<?>, DataComponentType<CompoundTag>> DISK_CONTENTS = COMPONENTS.register(
            "disk_contents", () -> DataComponentType.<CompoundTag>builder().persistent(CompoundTag.CODEC).build());

    static {
        FUNCTIONS.register("train_comes_back", () -> RideTests::trainComesBack);
        FUNCTIONS.register("break_stops_and_repair_resumes", () -> RideTests::breakStopsAndRepairResumes);
        FUNCTIONS.register("power_cut_holds_the_train", () -> RideTests::powerCutHoldsTheTrain);
        FUNCTIONS.register("cart_builds_and_repairs", () -> DesignerTests::cartBuildsAndRepairs);
        FUNCTIONS.register("build_stops_and_goes_on", () -> DesignerTests::buildStopsAndGoesOn);
        FUNCTIONS.register("broken_blocks_of_a_free_build_cost", () -> DesignerTests::brokenBlocksOfAFreeBuildCost);
        FUNCTIONS.register("plans_change_a_built_ride", () -> DesignerTests::plansChangeABuiltRide);
        FUNCTIONS.register("a_ride_of_every_kind", () -> FamilyTests::aRideOfEveryKind);
        FUNCTIONS.register("hanging_track_stands", () -> FamilyTests::hangingTrackStands);
        FUNCTIONS.register("another_material_loses_nothing", () -> FamilyTests::anotherMaterialLosesNothing);
        FUNCTIONS.register("paint_stays", () -> FamilyTests::paintStays);
        FUNCTIONS.register("every_family_goes_round", () -> FamilyRowTests::everyFamilyGoesRound);
        FUNCTIONS.register("trains_without_room_come_back", () -> DesignerTests::trainsWithoutRoomComeBack);
        FUNCTIONS.register("two_trains_share_a_ride", () -> TrainTests::twoTrainsShareARide);
        FUNCTIONS.register("moving_track_goes_round", () -> TrainTests::movingTrackGoesRound);
        FUNCTIONS.register("a_turntable_stops_and_goes_on", () -> TrainTests::aTurntableStopsAndGoesOn);
        FUNCTIONS.register("a_launch_waits_for_power", () -> TrainTests::aLaunchWaitsForPower);
        FUNCTIONS.register("a_train_is_stored_and_comes_back", () -> TrainTests::aTrainIsStoredAndComesBack);
        FUNCTIONS.register("tickets_and_gates", () -> ParkTests::ticketsAndGates);
        FUNCTIONS.register("solid_and_easy_to_board", () -> ParkTests::solidAndEasyToBoard);
        FUNCTIONS.register("sensor_camera_and_sign", () -> ParkTests::sensorCameraAndSign);
        FUNCTIONS.register("a_photo_is_paid_for", () -> ParkTests::paidPhoto);
        FUNCTIONS.register("a_weak_world_makes_a_slow_lap", () -> TrainTests::weakWorld);
        FUNCTIONS.register("animals_ride", () -> ParkTests::animalsRide);
        FUNCTIONS.register("effects_follow_their_signal", () -> ParkTests::effectsFollowTheirSignal);
        FUNCTIONS.register("songs_come_from_a_disk", () -> MusicTests::songsComeFromADisk);
        FUNCTIONS.register("a_sensor_gives_its_strength", () -> MusicTests::aSensorGivesItsStrength);
        FUNCTIONS.register("sky_wheel_goes_round", () -> FlatTests::skyWheel);
        FUNCTIONS.register("drop_tower_goes_round", () -> FlatTests::dropTower);
        FUNCTIONS.register("star_flyer_goes_round", () -> FlatTests::starFlyer);
        FUNCTIONS.register("carousel_goes_round", () -> FlatTests::carousel);
        FUNCTIONS.register("flat_ride_gives_its_parts_back", () -> FlatTests::partsComeBack);
        FUNCTIONS.register("power_cut_holds_the_carriage", () -> FlatTests::powerCut);
        FUNCTIONS.register("wheel_ticket_is_paid_once", () -> FlatTests::wheelTicket);
    }

    public NeroCoastersGameTests(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        ITEMS.register(modEventBus);
        COMPONENTS.register(modEventBus);
    }
}
