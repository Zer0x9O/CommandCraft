package io.github.zer0x9o.commandcraft;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Deterministic exercises for six units without a Minecraft client. */
class ManeuversTest {
    /** Reuse the field selection model from the previous milestone. */
    private PracticeField selectAll() {
        var field = new PracticeField();
        field.project(new CameraRig(), 0, 70, 480, 270);
        field.box(0, 0, 480, 270, false);
        return field;
    }

    /** Each formation must converge with distinct resting positions. */
    @Test
    void arrivals() {
        for (var mode : Maneuvers.Formation.values()) {
            var m = new Maneuvers((x, z) -> 70, 0, 0);
            m.formation = mode;
            assertEquals(6, m.move(selectAll(), new Maneuvers.Cell(18, 18)));
            for (int tick = 0; tick < 1200; tick++) m.tick(1. / 30);
            for (int i = 0; i < 6; i++) {
                var u = m.units[i];
                assertTrue(
                        u.route.isEmpty(),
                        mode + " unit " + i + " at " + u.x + "," + u.z + " next " + u.route.peek());
                for (int j = 0; j < i; j++) assertNotEquals(u.cell(), m.units[j].cell());
            }
        }
    }

    /** Confirm both unit classes can route through a gate with a step on the other side. */
    @Test
    void gate() {
        var m =
                new Maneuvers(
                        (x, z) -> x == 8 && (z < 4 || z > 10) ? Maneuvers.WALL : x > 10 ? 71 : 70,
                        0,
                        0);
        assertEquals(6, m.move(selectAll(), new Maneuvers.Cell(19, 0)));
        for (var u : m.units)
            for (var c : u.route) if (c.x() == 8) assertTrue(c.z() >= 4 && c.z() <= 10);
        for (int tick = 0; tick < 1500; tick++) m.tick(1. / 30);
        for (var u : m.units) assertEquals(71, u.y);
    }

    /** Reject an unreachable cliff and avoid deploying on open water. */
    @Test
    void blocked() {
        var m = new Maneuvers((x, z) -> x > 7 ? 82 : 70, 0, 0);
        var field = selectAll();
        field.click(0, false, false);
        assertEquals(0, m.move(field, new Maneuvers.Cell(14, 0)));
        assertThrows(
                IllegalArgumentException.class,
                () -> new Maneuvers((x, z) -> Maneuvers.WALL, 0, 0));
    }

    /** Vehicles rotate before driving. Infantry immediately face the new waypoint. */
    @Test
    void turn() {
        var m = new Maneuvers((x, z) -> 70, 0, 0);
        for (var u : m.units) u.route.add(new Maneuvers.Cell(u.cell().x() - 1, u.cell().z()));
        double tankX = m.units[4].x;
        m.tick(.03);
        assertEquals(tankX, m.units[4].x);
        assertEquals(.072, Math.abs(m.units[4].angle), 1e-6);
        assertEquals(Math.PI, Math.abs(m.units[0].angle), 1e-6);
    }

    /** Different travel directions force infantry and tanks to cross each other's routes. */
    @Test
    void congestionSweep() {
        var field = selectAll();
        for (var mode : Maneuvers.Formation.values())
            for (int i = 0; i < 32; i++) {
                var m = new Maneuvers((x, z) -> 70, 0, 0);
                m.formation = mode;
                var dest =
                        new Maneuvers.Cell(
                                (int) (20 * Math.cos(i * .2)), (int) (20 * Math.sin(i * .2)));
                assertEquals(6, m.move(field, dest));
                var goals = new Maneuvers.Cell[6];
                for (int j = 0; j < 6; j++) goals[j] = m.units[j].route.getLast();
                for (int tick = 0; tick < 1800; tick++) m.tick(1. / 60);
                for (int j = 0; j < 6; j++) {
                    assertEquals(goals[j], m.units[j].cell(), mode + " direction " + i);
                    assertTrue(m.units[j].route.isEmpty());
                }
            }
    }

    /** Verify picking is the inverse of the projected ground under several zoom levels. */
    @Test
    void groundPicking() {
        var view = new FieldView();
        for (double distance : new double[] {16, 28, 56}) {
            double side = distance * VisibilityMath.SIDE;
            view.set(.5 + side, 70 + distance * VisibilityMath.SIN, .5 - side, 400, 250, 70);
            for (int x = -4; x <= 4; x++)
                for (int z = -4; z <= 4; z++) {
                    double d = view.depth(x + .5, 70, z + .5);
                    int px = view.screenX(x + .5, z + .5, d),
                            py = view.screenY(x + .5, 70, z + .5, d);
                    assertEquals(new Maneuvers.Cell(x, z), view.pick(px, py, (a, b) -> 70));
                }
        }
    }

    /** Stop clears a destination without moving the actor any further. */
    @Test
    void halt() {
        var m = new Maneuvers((x, z) -> 70, 0, 0);
        m.move(selectAll(), new Maneuvers.Cell(17, 1));
        m.tick(.02);
        var u = m.units[0];
        u.stop();
        double x = u.x, z = u.z;
        m.tick(.02);
        assertEquals(x, u.x);
        assertEquals(z, u.z);
        assertEquals("Idle", u.action());
    }

    /** Infantry may use a gap one block wide, but the tank footprint cannot fit. */
    @Test
    void narrowGate() {
        var m = new Maneuvers((x, z) -> x == 9 && z != 0 ? Maneuvers.WALL : 70, 0, 0);
        var field = selectAll();
        field.click(0, false, false);
        assertEquals(1, m.move(field, new Maneuvers.Cell(15, 0)));
        field.click(4, false, false);
        assertEquals(0, m.move(field, new Maneuvers.Cell(15, 0)));
    }
}
