package za.co.neroland.nerocoasters.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.RideStatus;

class SignLayoutTest {

    private static List<SignLayout.Line> lines(String name, String banner) {
        return SignLayout.lines(new SignLayout.Words(name, "Single Rail Coaster", List.of("Excitement", "Intensity", "Nausea"),
                List.of("12.4", "7.0", "-"), "250 credits", "Wait: about 12 min", banner, true), text -> text.length() * 6);
    }

    @Test
    void everythingStaysOnTheFace() {
        for (String name : List.of("Go", "The Longest Name That A Ride Can Have Here")) {
            for (String banner : new String[] {null, "OUT OF ORDER"}) {
                for (SignLayout.Line line : lines(name, banner)) {
                    assertTrue(line.x() >= 0 && line.x() + line.text().length() * 6 * line.size() <= SignLayout.WIDE + 0.01,
                            line.toString());
                    assertTrue(line.y() >= 0 && line.y() + SignLayout.LETTER * line.size() <= SignLayout.HIGH, line.toString());
                }
            }
        }
    }

    @Test
    void theNamesOfTheRatingsAreNotCut() {
        assertEquals("Excitement", lines("Go", null).get(2).text());
    }

    @Test
    void aBannerTakesThePlaceOfPriceAndWait() {
        assertEquals(10, lines("Go", null).size());
        List<SignLayout.Line> closed = lines("Go", "OUT OF ORDER");
        assertEquals(9, closed.size());
        assertEquals(SignLayout.DANGER, closed.get(8).colour());
    }

    @Test
    void onlyARideThatRunsHasNoBanner() {
        for (RideStatus status : RideStatus.values()) {
            String banner = SignLayout.banner(status);
            if (status == RideStatus.RUNNING || status == RideStatus.BOARDING) {
                assertNull(banner);
            } else {
                assertTrue(List.of("closed", "building", "broken").contains(banner));
            }
        }
    }
}
