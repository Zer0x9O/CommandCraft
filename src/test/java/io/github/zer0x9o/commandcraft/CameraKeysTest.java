package io.github.zer0x9o.commandcraft;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Independent 26.4.1 scan code fixtures catch accidental character or GLFW comparisons. */
class CameraKeysTest {
    private final CameraKeys keys = new CameraKeys();
    private final CameraRig rig = new CameraRig();

    /** Check direction relative to the screen, repeats and complete stop on release. */
    @Test
    void physicalWasd() {
        // Each row holds the physical ID and expected signs of world X and Z.
        int[][] cases = {{26, -1, 1}, {4, 1, 1}, {22, 1, -1}, {7, -1, -1}};
        for (int[] row : cases) {
            rig.reset();
            assertTrue(keys.handle(row[0], true, rig));
            keys.handle(row[0], true, rig);
            keys.advance(rig, .05);
            double x = rig.x(), z = rig.z();
            assertTrue(x * row[1] > 0 && z * row[2] > 0);
            assertTrue(keys.handle(row[0], false, rig));
            keys.advance(rig, .05);
            assertEquals(x, rig.x());
            assertEquals(z, rig.z());
        }
    }

    /** Opposing keys must cancel until one is released. */
    @Test
    void cancelAndResume() {
        keys.handle(26, true, rig);
        keys.handle(22, true, rig);
        keys.advance(rig, .05);
        assertEquals(0, rig.x());
        keys.handle(22, false, rig);
        keys.advance(rig, .05);
        assertTrue(rig.x() < 0);
    }

    /** Physical Home must reset the pan and cancel pending zoom. */
    @Test
    void home() {
        keys.handle(7, true, rig);
        rig.scroll(3);
        keys.advance(rig, .05);
        keys.handle(7, false, rig);
        assertTrue(rig.distance() < 28 && rig.x() < 0);
        assertTrue(keys.handle(74, true, rig));
        keys.advance(rig, .05);
        assertEquals(28, rig.distance());
        assertEquals(0, rig.x());
        assertEquals(0, rig.z());
    }

    /** Escape must reach Screen.onClose. */
    @Test
    void escapePassesThrough() {
        assertFalse(keys.handle(41, true, rig));
        assertFalse(keys.handle(41, false, rig));
    }
}
