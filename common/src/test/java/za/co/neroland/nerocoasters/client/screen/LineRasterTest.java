package za.co.neroland.nerocoasters.client.screen;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.client.mesh.RideLines;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackPath;

class LineRasterTest {

    private static final int TRACK = 0xFFD5DBE2;

    private static RideLines ride(double stalled) {
        TrackPath path = TestTracks.path(TestTracks.familyRide());
        return RideLines.of(path, new short[0], List.of(new Support(62.5, 0.5, -3, 23)), stalled);
    }

    private static int count(LineRaster raster, int colour) {
        int out = 0;
        for (int pixel : raster.pixels) {
            out += pixel == colour ? 1 : 0;
        }
        return out;
    }

    @Test
    void theWholeRideFitsFromEverySide() {
        LineRaster raster = new LineRaster(196, 130);
        for (int yaw = 0; yaw < 360; yaw += 30) {
            for (double pitch : new double[] {LineRaster.LOWEST, 0, 30, LineRaster.HIGHEST}) {
                raster.draw(ride(Double.NaN), new LineRaster.View(yaw, pitch, 1), 1, -1, -1, true);
                assertTrue(count(raster, TRACK) > 60);
                for (int i = 0; i < raster.pixels.length; i++) {
                    int x = i % raster.width;
                    int y = i / raster.width;
                    if (x == 0 || y == 0 || x == raster.width - 1 || y == raster.height - 1) {
                        assertFalse(raster.pixels[i] == TRACK, "cut off at " + x + ", " + y);
                    }
                }
            }
        }
    }

    @Test
    void marksShowAndBlink() {
        LineRaster raster = new LineRaster(196, 130);
        RideLines ride = ride(100);
        raster.draw(ride, LineRaster.View.START, 2, 3, 5, true);
        int red = 0xFFFF4B3E;
        int lime = 0xFFC8F02E;
        assertTrue(count(raster, red) > 30);
        int limes = count(raster, lime);
        raster.draw(ride, LineRaster.View.START, 2, -1, 5, false);
        assertEquals(0, count(raster, red));
        assertTrue(count(raster, lime) < limes);
    }

    @Test
    void drawingTwiceIsTheSame() {
        LineRaster raster = new LineRaster(80, 60);
        raster.draw(ride(Double.NaN), LineRaster.View.START, 1, 0, -1, true);
        int[] first = raster.pixels.clone();
        raster.draw(ride(Double.NaN), LineRaster.View.START.zoomed(3), 1, 0, -1, true);
        raster.draw(ride(Double.NaN), LineRaster.View.START, 1, 0, -1, true);
        assertArrayEquals(first, raster.pixels);
    }

    @Test
    void theViewStaysInItsLimits() {
        LineRaster.View view = LineRaster.View.START.turned(5000, 5000).zoomed(100);
        assertEquals(LineRaster.HIGHEST, view.pitch());
        assertEquals(LineRaster.LARGEST, view.zoom());
        view = view.turned(0, -5000).zoomed(-200);
        assertEquals(LineRaster.LOWEST, view.pitch());
        assertEquals(LineRaster.SMALLEST, view.zoom());
    }
}
