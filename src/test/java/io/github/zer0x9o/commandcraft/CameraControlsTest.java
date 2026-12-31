package io.github.zer0x9o.commandcraft;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Cover edge, drag, heading and timing behavior with deterministic frame intervals. */
class CameraControlsTest {
    /** Negative coordinates and an outside cursor must never move the camera. */
    @Test
    void edgeBands() {
        assertEquals(0, CameraRig.edge(-1, 320));
        assertEquals(-1, CameraRig.edge(0, 320));
        assertEquals(0, CameraRig.edge(6, 320));
        assertEquals(1, CameraRig.edge(314, 320));
        assertEquals(0, CameraRig.edge(320, 320));
    }

    /** One second covers 14 blocks regardless of frame rate. */
    @Test
    void frameRates() {
        for (int frames : new int[] {20, 30, 60, 144}) {
            var rig = new CameraRig();
            for (int i = 0; i < frames; i++) rig.advance(0, 1, 1.0 / frames);
            assertEquals(14, Math.hypot(rig.x(), rig.z()), 1e-8);
            double before = rig.x();
            rig.advance(0, 0, .05);
            assertEquals(before, rig.x());
        }
    }

    /** Changing direction without an idle frame must immediately preserve full speed. */
    @Test
    void reverseOrTurn() {
        for (int[] axis : new int[][] {{0, -1}, {1, 0}}) {
            var rig = new CameraRig();
            for (int i = 0; i < 12; i++) rig.advance(0, 1, .05);
            assertEquals(14, rig.panSpeed(), 1e-8);
            rig.advance(axis[0], axis[1], .05);
            assertEquals(14, rig.panSpeed(), 1e-8);
        }
    }

    /** A shallow diagonal correction should retain forward momentum. */
    @Test
    void diagonalTransition() {
        var rig = new CameraRig();
        for (int i = 0; i < 12; i++) rig.advance(0, 1, .05);
        rig.advance(1, 1, .05);
        assertEquals(14, rig.panSpeed(), 1e-8);
        rig.advance(0, 0, .05);
        assertEquals(0, rig.panSpeed());
    }

    /** Keyboard and edge inputs start instantly after Home or release. */
    @Test
    void immediateStart() {
        var rig = new CameraRig();
        var keys = new CameraKeys();
        for (int i = 0; i < 3; i++) {
            rig.reset();
            keys.advance(rig, 1. / 120, 1, 0);
            assertEquals(14, rig.panSpeed(), 1e-8);
            keys.advance(rig, 1. / 120, 0, 0);
            assertEquals(0, rig.panSpeed());
        }
    }

    /** The readout reports zero when input pushes straight into the boundary. */
    @Test
    void boundaryStopsReadout() {
        var rig = new CameraRig();
        for (int i = 0; i < 300; i++) rig.advance(1, 0, .05);
        assertEquals(0, rig.panSpeed(), 1e-8);
    }

    /** Dragging with the middle mouse button and movement share a single radial boundary. */
    @Test
    void dragLimit() {
        var rig = new CameraRig();
        rig.drag(10000, 0, 300);
        assertTrue(rig.x() > 0 && rig.z() > 0);
        assertEquals(128, Math.hypot(rig.x(), rig.z()), 1e-8);
    }

    /** F7 is no longer a camera command. */
    @Test
    void f7PassesThrough() {
        var rig = new CameraRig();
        var keys = new CameraKeys();
        assertFalse(keys.handle(64, true, rig));
        rig.advance(0, 1, .05);
        assertEquals(.7, Math.hypot(rig.x(), rig.z()), 1e-8);
    }

    /** A held key overrides an opposing edge until focus is lost. */
    @Test
    void keyboardPriority() {
        var rig = new CameraRig();
        var keys = new CameraKeys();
        keys.handle(26, true, rig);
        keys.advance(rig, .05, 0, -1);
        assertTrue(rig.z() > 0);
        keys.clear();
        keys.advance(rig, .05, 0, -1);
        assertEquals(0, rig.z(), 1e-8);
    }
}
