package io.github.zer0x9o.commandcraft;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Exercise the same projected coordinates that drive the practice overlay. */
class PracticeFieldTest {
    private final PracticeField field = new PracticeField();
    private final CameraRig rig = new CameraRig();

    /** Approximate the scaled viewport in the Windows preview. */
    @BeforeEach
    void prepare() {
        field.project(rig, 0, 70, 424, 240);
    }

    /** Markers remain individually addressable under the three zoom presets. */
    @Test
    void zoom() {
        for (int wheel : new int[] {0, 100, -100}) {
            rig.scroll(wheel);
            for (int frame = 0; frame < 100; frame++) rig.advance(0, 0, .05);
            field.project(rig, 0, 70, 424, 240);
            for (int i = 0; i < 10; i++) assertEquals(i, field.hit(field.x(i), field.y(i)));
        }
    }

    /** Shift toggles a single member. A blank click clears the set. */
    @Test
    void toggle() {
        field.click(0, false, false);
        field.click(1, true, false);
        assertEquals(2, field.count());
        field.click(0, true, false);
        assertFalse(field.selected(0));
        assertTrue(field.selected(1));
        field.click(-1, false, false);
        assertEquals(0, field.count());
    }

    /** Reverse drags include friendlies only and Shift extends a box. */
    @Test
    void drag() {
        field.box(424, 240, 0, 0, false);
        assertEquals(6, field.count());
        field.box(field.x(1), field.y(1), field.x(0), field.y(0), false);
        assertEquals(2, field.count());
        field.box(field.x(4), field.y(4), field.x(5), field.y(5), true);
        assertEquals(4, field.count());
    }

    /** Class matching selects visible infantry or tanks without adding the other type. */
    @Test
    void sameType() {
        field.click(1, false, true);
        assertEquals(4, field.count());
        field.click(5, true, true);
        assertEquals(6, field.count());
        field.click(4, false, true);
        assertEquals(2, field.count());
    }

    /** Confirm a double click cannot recruit offscreen markers of the same type. */
    @Test
    void visibleOnly() {
        field.project(rig, 0, 70, 55, 240);
        field.click(1, false, true);
        assertEquals(2, field.count());
    }

    /** Group storage snapshots a selection and supports additive recall. */
    @Test
    void groups() {
        for (int slot = 0; slot < 10; slot++) {
            field.click(3, false, false);
            field.group(slot, true, false);
            field.click(5, false, false);
            field.group(slot, false, true);
            assertEquals(2, field.count());
            field.group(slot, false, false);
            assertTrue(field.selected(3));
            assertEquals(1, field.count());
        }
    }

    /** Hover actions match right click previews. */
    @Test
    void orders() {
        assertEquals(PracticeField.Order.ATTACK, field.order(6));
        field.click(2, false, false);
        assertEquals(PracticeField.Order.MOVE, field.order(-1));
        assertEquals(PracticeField.Order.ATTACK, field.order(6));
        assertEquals(PracticeField.Order.BUILD, field.order(7));
        assertEquals(PracticeField.Order.REPAIR, field.order(8));
        assertEquals(PracticeField.Order.HARVEST, field.order(9));
    }

    /** Obstruction overrides easing on ascent. Descent must remain gradual. */
    @Test
    void clearance() {
        assertEquals(10, VisibilityMath.safeY(0, 0, 10, .01));
        double eased = VisibilityMath.safeY(0, 10, 0, .05);
        assertTrue(eased > 0 && eased < 10);
    }

    /** The leaf mask includes both ends of the camera ray and excludes distant trees. */
    @Test
    void mask() {
        for (int length : new int[] {16, 28, 56}) {
            assertTrue(VisibilityMath.inside(0, 0, 0, length));
            double side = length * VisibilityMath.SIDE;
            assertTrue(VisibilityMath.inside(side, length * VisibilityMath.SIN, -side, length));
            assertFalse(VisibilityMath.inside(50, 0, 50, length));
        }
    }

    /** The exact target sequence that previously cleared the player's unit selection. */
    @Test
    void inspectAndIssue() {
        field.click(0, false, true);
        for (int id = 6; id < 10; id++) {
            field.click(id, false, false);
            assertEquals(id, field.target());
            assertEquals(4, field.count());
            assertEquals(field.order(id), field.preview(id));
            assertEquals(4, field.count());
        }
    }

    /** Without a squad, hovering and inspecting still explain the target's action. */
    @Test
    void withoutUnits() {
        for (int id = 6; id < 10; id++) {
            assertNotEquals(PracticeField.Order.SELECT, field.preview(id));
            assertEquals(id, field.target());
            assertEquals(0, field.count());
        }
    }

    /** The full painted square must respond, including fractional clicks in corners. */
    @Test
    void corners() {
        for (int i = 0; i < 10; i++)
            for (double dx : new double[] {-6, 6.95})
                for (double dy : new double[] {-6, 6.95})
                    assertEquals(i, field.hit(field.x(i) + dx, field.y(i) + dy));
    }

    /** Moving on empty ground clears the target and keeps the existing group. */
    @Test
    void groundAfterTarget() {
        field.click(4, false, false);
        field.click(6, false, false);
        assertEquals(PracticeField.Order.MOVE, field.preview(-1));
        assertEquals(-1, field.target());
        assertTrue(field.selected(4));
        field.click(-1, false, false);
        assertEquals(0, field.count());
    }
}
