package io.github.zer0x9o.commandcraft;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Verify camera geometry independently of the renderer. */
class CameraRigTest {
    /** Forward points diagonally in the chosen horizontal basis (-X,+Z). */
    @Test
    void direction() {
        var rig = new CameraRig();
        rig.advance(0, 1, .05);
        assertTrue(rig.x() < 0);
        assertEquals(-rig.x(), rig.z(), 1e-9);
    }

    /** Holding two keys must not increase speed. */
    @Test
    void diagonal() {
        var rig = new CameraRig();
        rig.advance(1, 1, .05);
        assertEquals(14 * .05, Math.hypot(rig.x(), rig.z()), 1e-9);
    }

    /** A long frame cannot jump the view across the map. */
    @Test
    void bounds() {
        var rig = new CameraRig();
        rig.advance(1, 0, 35);
        assertEquals(14 * .05, Math.hypot(rig.x(), rig.z()), 1e-9);
        for (int i = 0; i < 1000; i++) rig.advance(1, 0, .05);
        assertEquals(128, Math.hypot(rig.x(), rig.z()), 1e-9);
    }

    /** Wheel bursts stay within bounds and reset clears pending zoom. */
    @Test
    void zoomAndHome() {
        var rig = new CameraRig();
        for (int sign : new int[] {1, -1}) {
            rig.scroll(sign * 100);
            for (int i = 0; i < 100; i++) rig.advance(0, 1, .05);
            assertEquals(sign == 1 ? 16 : 56, rig.distance(), 1e-9);
        }
        rig.reset();
        rig.advance(0, 0, .05);
        assertEquals(28, rig.distance());
        assertEquals(0, Math.hypot(rig.x(), rig.z()));
    }
}
