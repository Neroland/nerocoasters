package za.co.neroland.nerocoasters.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

class ChaseCameraTest {

    private static final TrackPath HILLS = TestTracks.path(TestTracks.familyRide());
    private static final TrackPath LOOP = TestTracks.path(TestTracks.loop());
    private static final int CARS = 4;

    private interface Look {
        void at(CarPlaces places, double[] cars, int car, int seat, double yaw, double pitch, String what);
    }

    private static double[] train(Family family, double front) {
        double[] cars = new double[CARS];
        for (int i = 0; i < CARS; i++) {
            cars[i] = front - i * family.forces(1, CARS).spacing();
        }
        return cars;
    }

    /** Every seat of every kind, all the way round the track, looking everywhere. */
    private static void everywhere(TrackPath track, Look look) {
        for (Family family : Family.values()) {
            if (track == LOOP && !family.limits().inverts()) {
                continue;
            }
            CarPlaces places = CarPlaces.of(track, family);
            for (double s = 0; s < track.length(); s += 6.5) {
                double[] cars = train(family, s);
                for (int car = 0; car < CARS; car++) {
                    for (int seat = 0; seat < places.seats(); seat++) {
                        for (int yaw = -180; yaw < 180; yaw += 20) {
                            for (int pitch = -90; pitch <= 90; pitch += 30) {
                                look.at(places, cars, car, seat, yaw, pitch, family + " car " + car + " seat " + seat
                                        + " at " + s + " looking " + yaw + ", " + pitch);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void neverInACar(TrackPath track) {
        everywhere(track, (places, cars, car, seat, yaw, pitch, what) -> {
            ChaseCamera.Shot shot = ChaseCamera.of(places, cars, car, seat, yaw, pitch);
            Vec at = shot.at();
            for (int i = 0; i < cars.length; i++) {
                double[] p = ChaseCamera.inCar(places, cars[i], at);
                for (ChaseCamera.Box box : ChaseCamera.boxes(places.family(), i == 0)) {
                    boolean in = p[0] > box.back() && p[0] < box.ahead() && p[1] > box.low() && p[1] < box.high()
                            && Math.abs(p[2]) < box.beside();
                    assertTrue(!in || i == car, what + " is in car " + i);
                    // Nor is there one on the way out, which a wall may stop anywhere.
                    boolean free = box.hit(ChaseCamera.inCar(places, cars[i], shot.eyes()),
                            ChaseCamera.inCar(places, cars[i], shot.from())) == 1;
                    assertTrue(free || i == car, what + " goes out through car " + i);
                }
            }
        });
    }

    @Test
    void theCameraIsNeverInAnotherCar() {
        neverInACar(HILLS);
    }

    @Test
    void norInALoop() {
        neverInACar(LOOP);
    }

    /** Looking ahead or back, as riders mostly do, nothing comes between the camera and the rider. */
    @Test
    void theUsualViewsKeepTheirDistance() {
        for (Family family : Family.values()) {
            CarPlaces places = CarPlaces.of(HILLS, family);
            for (double s = 0; s < HILLS.length(); s += 3.5) {
                double[] cars = train(family, s);
                for (int car = 0; car < CARS; car++) {
                    for (int seat = 0; seat < places.seats(); seat++) {
                        for (int yaw = -180; yaw <= 180; yaw += 180) {
                            ChaseCamera.Shot shot = ChaseCamera.of(places, cars, car, seat, yaw, 0);
                            double far = shot.at().minus(shot.from()).length();
                            // The locomotive is higher than any other car, so it is in the way further off.
                            double least = family == Family.MINE_TRAIN ? 1.9 : 3;
                            assertTrue(far >= least, family + " car " + car + " seat " + seat + " at " + s + " looking " + yaw
                                    + " from only " + far);
                        }
                    }
                }
            }
        }
    }

    @Test
    void theCameraNeverGoesUnderACarOnTheTrackOrOverAHangingOne() {
        everywhere(HILLS, (places, cars, car, seat, yaw, pitch, what) -> {
            ChaseCamera.Shot shot = ChaseCamera.of(places, cars, car, seat, yaw, pitch);
            double height = ChaseCamera.inCar(places, cars[car], shot.at())[1];
            assertTrue(places.family().hangs() ? height < 0.1 : height > 1, () -> what + " is at " + height);
        });
    }

    @Test
    void theRiderStaysInThePicture() {
        everywhere(LOOP, (places, cars, car, seat, yaw, pitch, what) -> {
            ChaseCamera.Shot shot = ChaseCamera.of(places, cars, car, seat, yaw, pitch);
            Quaternionf view = RideView.look(RideView.frame(shot.along(), shot.up()), (float) shot.yaw(), (float) shot.pitch());
            Vector3f ahead = view.transform(new Vector3f(0, 0, -1));
            Vec way = shot.from().minus(shot.at()).unit();
            double angle = Math.toDegrees(Math.acos(Math.min(1, way.dot(new Vec(ahead.x, ahead.y, ahead.z)))));
            assertTrue(angle < 26, () -> what + " is off by " + angle);
        });
    }

    @Test
    void aHangingRiderIsSeenFromTheirOwnSide() {
        CarPlaces places = CarPlaces.of(HILLS, Family.INVERTED);
        double[] cars = train(Family.INVERTED, 14);
        assertTrue(ChaseCamera.inCar(places, cars[1], ChaseCamera.of(places, cars, 1, 0, 0, 0).at())[2] > 2);
        assertTrue(ChaseCamera.inCar(places, cars[1], ChaseCamera.of(places, cars, 1, 1, 0, 0).at())[2] < -2);
    }

    @Test
    void aTubTurnsInAStillPicture() {
        CarPlaces places = CarPlaces.of(HILLS, Family.SPINNER);
        double s = 85;
        assertTrue(Math.abs(places.spin().at(s)) > 5, "the tub should be turned here");
        double[] cars = {s};
        Vec a = ChaseCamera.of(places, cars, 0, 0, 0, 0).at();
        double[] p = ChaseCamera.inCar(places, s, a);
        assertEquals(0, p[2], 1e-6);
        assertTrue(p[0] < -4);
    }
}
