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
        assertEquals(.15, Math.abs(m.units[4].angle), 1e-6);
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

    /** Compare actual progress in two clear parallel lanes with no turning delay. */
    @Test
    void tanksOvertakeInfantry() {
        var m = new Maneuvers((x, z) -> 70, 0, 0);
        for (int i = 0; i < 6; i++) {
            var u = m.units[i];
            u.x = .5;
            u.z = 10 * i + .5;
            if (i == 0 || i == 4)
                for (int x = 1; x <= 20; x++) u.route.add(new Maneuvers.Cell(x, 10 * i));
        }
        for (int tick = 0; tick < 120; tick++) m.tick(1. / 60);
        assertTrue(m.units[4].x - .5 > 1.4 * (m.units[0].x - .5));
        assertEquals(4.4, m.units[0].speed);
    }

    /** Verify the units actually arrive at distinct assigned slots within the drill budget. */
    private Maneuvers.Cell[] settle(Maneuvers m) {
        var slots = new Maneuvers.Cell[6];
        for (int i = 0; i < 6; i++) {
            var u = m.units[i];
            slots[i] = u.route.isEmpty() ? u.cell() : u.route.getLast();
        }
        for (int tick = 0; tick < 1800; tick++) m.tick(1. / 60);
        for (int i = 0; i < 6; i++) {
            assertTrue(m.units[i].route.isEmpty());
            assertEquals(slots[i], m.units[i].cell());
            for (int j = 0; j < i; j++) assertNotEquals(slots[j], slots[i]);
        }
        return slots;
    }

    /** Cycle every layout at rest and return to the exact same line without a ground order. */
    @Test
    void reformWithoutDrift() {
        var m = new Maneuvers((x, z) -> 70, 0, 0);
        var squad = selectAll();
        m.formation = Maneuvers.Formation.LINE;
        assertEquals(6, m.regroup(squad));
        var line = settle(m);
        for (var mode : Maneuvers.Formation.values()) {
            m.formation = mode;
            assertEquals(6, m.regroup(squad));
            var slots = settle(m);
            double dx = 0, dz = 0;
            for (var cell : slots) {
                dx += cell.x();
                dz += cell.z();
            }
            assertEquals(1, dx / 6, .85);
            assertEquals(-1, dz / 6, .85);
        }
        m.formation = Maneuvers.Formation.LINE;
        assertEquals(6, m.regroup(squad));
        assertArrayEquals(line, settle(m));
    }

    /** Hotkeys can cycle layouts quickly while units are still shuffling into position. */
    @Test
    void changeLayoutDuringRegroup() {
        var m = new Maneuvers((x, z) -> 70, 0, 0);
        var squad = selectAll();
        m.formation = Maneuvers.Formation.LINE;
        m.regroup(squad);
        for (int i = 0; i < 20; i++) m.tick(1. / 60);
        m.formation = Maneuvers.Formation.COLUMN;
        assertEquals(6, m.regroup(squad));
        var slots = settle(m);
        assertTrue(slots[0].x() < slots[5].x() && slots[0].z() > slots[5].z());
    }

    /** Preserve a move already in progress, but allow a fresh formation after Halt. */
    @Test
    void travelAndHalt() {
        var m = new Maneuvers((x, z) -> 70, 0, 0);
        var squad = selectAll();
        m.move(squad, new Maneuvers.Cell(20, 0));
        var end = m.units[0].route.getLast();
        m.formation = Maneuvers.Formation.WEDGE;
        assertEquals(-1, m.regroup(squad));
        assertEquals(end, m.units[0].route.getLast());
        for (var u : m.units) u.stop();
        assertEquals(6, m.regroup(squad));
        settle(m);
    }

    /** A pair may straddle a blocked center. Unselected actors keep their positions. */
    @Test
    void partialSquadAroundWater() {
        var m = new Maneuvers((x, z) -> x == 0 && z == 0 ? Maneuvers.WALL : 70, 0, 0);
        var squad = selectAll();
        squad.click(0, false, false);
        assertEquals(-1, m.regroup(squad));
        squad.click(1, true, false);
        m.units[0].x = -4.5;
        m.units[1].x = 5.5;
        m.units[0].z = m.units[1].z = .5;
        m.formation = Maneuvers.Formation.LINE;
        assertEquals(2, m.regroup(squad));
        for (int i = 2; i < 6; i++) assertTrue(m.units[i].route.isEmpty());
        for (int i = 0; i < 2; i++)
            for (var c : m.units[i].route) assertNotEquals(new Maneuvers.Cell(0, 0), c);
    }

    /** A shallow heading correction must not introduce a stationary tick. */
    @Test
    void rollingTurns() {
        var m = new Maneuvers((x, z) -> 70, 0, 0);
        var tank = m.units[4];
        tank.x = 20.5;
        tank.z = 20.5;
        tank.route.add(new Maneuvers.Cell(21, 21));
        m.tick(1. / 60);
        assertTrue(tank.angle > 0 && tank.angle < Math.PI / 4);
        assertEquals(10. / 60, Math.hypot(tank.x - 20.5, tank.z - 20.5), 1e-8);
    }

    /** A waiting infantry group should not pin a tank on the last part of its route. */
    @Test
    void parkedInfantryDetour() {
        var m = new Maneuvers((x, z) -> 70, 0, 0);
        var squad = selectAll();
        squad.click(4, false, false);
        for (int i = 0; i < 4; i++) {
            m.units[i].x = 4.5 + i;
            m.units[i].z = .5;
        }
        var tank = m.units[4];
        tank.x = .5;
        tank.z = .5;
        var goal = new Maneuvers.Cell(11, 0);
        assertEquals(1, m.move(squad, goal));
        for (var cell : tank.route)
            if (cell.x() >= 4 && cell.x() <= 7) assertTrue(Math.abs(cell.z()) >= 2);
        for (int tick = 0; tick < 240; tick++) m.tick(1. / 60);
        assertEquals(goal, tank.cell());
        assertTrue(tank.route.isEmpty());
    }

    /** Compare both tanks to the last infantry arrival in each mixed formation on flat ground. */
    @Test
    void mixedSquadArrivalSweep() {
        var squad = selectAll();
        for (var mode : Maneuvers.Formation.values())
            for (int i = 0; i < 32; i++) {
                var m = new Maneuvers((x, z) -> 70, 0, 0);
                m.formation = mode;
                var goal =
                        new Maneuvers.Cell(
                                (int) (30 * Math.cos(i * .2)), (int) (30 * Math.sin(i * .2)));
                assertEquals(6, m.move(squad, goal));
                var slots = new Maneuvers.Cell[6];
                for (int k = 0; k < 6; k++) slots[k] = m.units[k].route.getLast();
                int[] finish = new int[6];
                for (int tick = 1; tick <= 1800; tick++) {
                    m.tick(1. / 60);
                    int remaining = 0;
                    for (int k = 0; k < 6; k++) {
                        if (!m.units[k].route.isEmpty()) remaining++;
                        else if (finish[k] == 0) finish[k] = tick;
                    }
                    if (remaining == 0) break;
                }
                for (int k = 0; k < 6; k++) {
                    assertTrue(finish[k] > 0);
                    assertEquals(slots[k], m.units[k].cell());
                }
                int lastFoot =
                        Math.max(Math.max(finish[0], finish[1]), Math.max(finish[2], finish[3]));
                assertTrue(Math.max(finish[4], finish[5]) < lastFoot, mode + " direction " + i);
            }
    }
}
