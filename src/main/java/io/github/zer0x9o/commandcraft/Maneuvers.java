package io.github.zer0x9o.commandcraft;

import java.util.*;

/**
 * Movement exercise for six units independent of the client. Coordinates use absolute world blocks.
 */
public final class Maneuvers {
    public static final int WALL = Integer.MIN_VALUE;

    // Unobstructed travel in blocks per second. Armor still needs time to turn.
    private static final double INFANTRY_SPEED = 4.4;
    private static final double TANK_SPEED = 10.0;
    // Turn in place for sharp reversals. A grid diagonal can be taken while rolling.
    private static final double TURN_RATE = 5.0;
    private static final double ROLLING_ANGLE = Math.toRadians(60);

    public enum Formation {
        AUTO,
        LINE,
        COLUMN,
        WEDGE,
        BOX
    }

    /** Return the elevation of a usable outdoor surface or WALL. */
    public interface Terrain {
        int height(int x, int z);
    }

    /** A single route step, expressed as an integer column. */
    public record Cell(int x, int z) {}

    private record Node(Cell cell, double g, double score, Node parent) {}

    // A shared pivot prevents cumulative drift when cycling layouts between grid cells.
    private record Pivot(int mask, double x, double z) {}

    /** One simulated actor. Heading zero points east, increasing toward positive Z. */
    public static final class Unit {
        public final boolean tank;
        public final int hp;
        public final double speed, radius;
        public double x, y, z, angle, step;
        public final ArrayDeque<Cell> route = new ArrayDeque<>();
        private double wait, waypointTime;
        private boolean yielding;
        private Pivot pivot;

        /** Spawn at a free cell center. Combat is outside this movement exercise. */
        private Unit(Cell cell, int elevation, boolean vehicle) {
            tank = vehicle;
            hp = tank ? 400 : 100;
            speed = tank ? TANK_SPEED : INFANTRY_SPEED;
            radius = tank ? 1.05 : .39;
            x = cell.x + .5;
            z = cell.z + .5;
            y = elevation;
        }

        /**
         * @return occupied cell for replanning
         */
        public Cell cell() {
            return new Cell((int) Math.floor(x), (int) Math.floor(z));
        }

        /**
         * @return short action for the command panel
         */
        public String action() {
            return route.isEmpty() ? "Idle" : yielding ? "Yielding" : "Moving";
        }

        /** Stop immediately and clear the destination. */
        public void stop() {
            route.clear();
            pivot = null;
            wait = waypointTime = 0;
            yielding = false;
        }
    }

    private final Terrain map;
    public final Unit[] units = new Unit[6];
    public Formation formation = Formation.AUTO;

    /** Deploy infantry ahead of armor, searching locally for safe alternatives. */
    public Maneuvers(Terrain map, int x, int z) {
        this.map = map;
        Set<Cell> occupied = new HashSet<>();
        // Claim wider tank positions first so foot soldiers cannot crowd the spawn.
        for (int i = 5; i >= 0; i--) {
            double side = i < 4 ? (i - 1.5) * 3 : (i - 4.5) * 5;
            double back = i < 4 ? 0 : 4;
            Cell desired =
                    new Cell(
                            x + (int) Math.round((back - side) * .7071),
                            z - (int) Math.round((back + side) * .7071));
            Cell c = nearest(desired, i >= 4, occupied, 12);
            if (c == null)
                throw new IllegalArgumentException("Find open, dry ground for six units");
            reserve(occupied, c, i >= 4 ? 2 : 1);
            units[i] = new Unit(c, map.height(c.x, c.z), i >= 4);
        }
    }

    /** Reserve nearby destinations to avoid stacking units. */
    private static void reserve(Set<Cell> taken, Cell c, int padding) {
        for (int x = -padding; x <= padding; x++)
            for (int z = -padding; z <= padding; z++) taken.add(new Cell(c.x + x, c.z + z));
    }

    /** Tanks require a clear footprint three blocks wide with at most one block of relief. */
    private boolean open(Cell c, boolean tank) {
        int h = map.height(c.x, c.z);
        if (h == WALL) return false;
        if (tank)
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    int other = map.height(c.x + dx, c.z + dz);
                    if (other == WALL || Math.abs(other - h) > 1) return false;
                }
        return true;
    }

    /** Search expanding square rings, keeping blocked tiles and claimed slots unavailable. */
    private Cell nearest(Cell goal, boolean tank, Set<Cell> taken, int limit) {
        for (int r = 0; r <= limit; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    Cell c = new Cell(goal.x + dx, goal.z + dz);
                    if (!taken.contains(c) && open(c, tank)) return c;
                }
        return null;
    }

    /** Check both ends of a step. A ledge one block high is traversable. */
    private boolean step(Cell from, Cell to, boolean tank) {
        return open(to, tank) && Math.abs(map.height(from.x, from.z) - map.height(to.x, to.z)) <= 1;
    }

    /** Bounded A* with slope cost and no diagonal passage through blocked corners. */
    private ArrayDeque<Cell> path(Unit u, Cell goal, Set<Cell> parked) {
        var queue = new PriorityQueue<Node>(Comparator.comparingDouble(Node::score));
        var best = new HashMap<Cell, Double>();
        Cell start = u.cell();
        queue.add(new Node(start, 0, 0, null));
        best.put(start, 0.);
        for (int budget = 4096; budget > 0 && !queue.isEmpty(); budget--) {
            Node node = queue.remove();
            Cell c = node.cell;
            if (node.g > best.get(c)) continue;
            if (c.equals(goal)) {
                var result = new ArrayDeque<Cell>();
                while (node.parent != null) {
                    result.addFirst(node.cell);
                    node = node.parent;
                }
                if (result.isEmpty()) result.add(goal);
                return result;
            }
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    Cell next = new Cell(c.x + dx, c.z + dz);
                    if (!step(c, next, u.tank)) continue;
                    if (dx * dz != 0
                            && (!step(c, new Cell(c.x + dx, c.z), u.tank)
                                    || !step(c, new Cell(c.x, c.z + dz), u.tank))) continue;
                    double cost =
                            node.g
                                    + (dx * dz == 0 ? 1 : Math.sqrt(2))
                                    + .35
                                            * Math.abs(
                                                    map.height(next.x, next.z)
                                                            - map.height(c.x, c.z));
                    // Prefer open lanes around parked units. A soft cost leaves narrow gates
                    // usable.
                    if (u.tank && parked.contains(next)) cost += 6;
                    if (cost >= best.getOrDefault(next, Double.POSITIVE_INFINITY)) continue;
                    best.put(next, cost);
                    queue.add(
                            new Node(
                                    next,
                                    cost,
                                    cost + Math.hypot(next.x - goal.x, next.z - goal.z),
                                    node));
                }
        }
        return null;
    }

    /** A ground order keeps the clicked point at the front of the formation. */
    public int move(PracticeField selection, Cell goal) {
        if (selection.count() == 0 || map.height(goal.x, goal.z) == WALL) return 0;
        return plan(selection, goal, null);
    }

    /**
     * Apply the current layout to an idle squad. Allow another formation change during regrouping,
     * but never cancel a travel order just because the player cycles layouts.
     *
     * @return accepted slots, or minus one if this layout is saved for the next move
     */
    public int regroup(PracticeField selection) {
        int count = selection.count();
        if (count < 2) return -1;
        int mask = 0;
        double x = 0, z = 0;
        Pivot previous = null;
        boolean same = true;
        for (int i = 0; i < units.length; i++) {
            if (!selection.selected(i)) continue;
            Unit u = units[i];
            if (!u.route.isEmpty() && u.pivot == null) return -1;
            if (mask == 0) previous = u.pivot;
            same &= previous == u.pivot;
            mask |= 1 << i;
            x += u.x;
            z += u.z;
        }
        Pivot center =
                same && previous != null && previous.mask == mask
                        ? previous
                        : new Pivot(mask, x / count, z / count);
        return plan(selection, null, center);
    }

    /** Lateral displacement from the row center. The final row can be incomplete. */
    private static double across(Formation layout, int slot, int count, int cols) {
        if (layout == Formation.WEDGE) return (slot % 2 == 0 ? 1 : -1) * back(layout, slot, cols);
        int width = Math.min(cols, count - (slot / cols) * cols);
        return (slot % cols - (width - 1) * .5) * 3;
    }

    /** Rows and successive pairs of wedge wings are three blocks apart. */
    private static double back(Formation layout, int slot, int cols) {
        return (layout == Formation.WEDGE ? (slot + 1) / 2 : slot / cols) * 3;
    }

    /** Share the same terrain checks and search budget for movement and local regrouping. */
    private int plan(PracticeField selection, Cell goal, Pivot pivot) {
        int count = selection.count(), assigned = 0;
        double cx = 0, cz = 0;
        Set<Cell> taken = new HashSet<>();
        Set<Cell> parked = new HashSet<>();
        for (int i = 0; i < units.length; i++) {
            Unit u = units[i];
            if (selection.selected(i)) {
                cx += u.x;
                cz += u.z;
            } else {
                reserve(taken, u.cell(), 1);
                if (u.route.isEmpty()) reserve(parked, u.cell(), u.tank ? 2 : 1);
            }
        }
        // Without a destination, point toward the top of the fixed camera view.
        double dir =
                pivot == null
                        ? Math.atan2(goal.z + .5 - cz / count, goal.x + .5 - cx / count)
                        : 3 * Math.PI / 4;
        double fx = Math.cos(dir), fz = Math.sin(dir);
        Formation layout =
                formation == Formation.AUTO
                        ? (count <= 3 ? Formation.LINE : Formation.BOX)
                        : formation;
        int cols =
                layout == Formation.LINE
                        ? count
                        : layout == Formation.COLUMN ? 1 : (int) Math.ceil(Math.sqrt(count));

        // Center the actual slots, including uneven wedges. The pivot itself may be water.
        double meanSide = 0, meanBack = 0;
        if (pivot != null) {
            for (int i = 0; i < count; i++) {
                meanSide += across(layout, i, count, cols);
                meanBack += back(layout, i, cols);
            }
            meanSide /= count;
            meanBack /= count;
        }
        double originX = pivot == null ? goal.x : pivot.x - .5;
        double originZ = pivot == null ? goal.z : pivot.z - .5;
        int slot = 0;
        for (int i = 0; i < units.length; i++) {
            if (!selection.selected(i)) continue;
            Unit u = units[i];
            double side = across(layout, slot, count, cols) - meanSide;
            double depth = back(layout, slot, cols) - meanBack;
            slot++;
            Cell requested =
                    new Cell(
                            (int) Math.round(originX - fz * side - fx * depth),
                            (int) Math.round(originZ + fx * side - fz * depth));
            Cell dest = nearest(requested, u.tank, taken, 4);
            if (dest == null) continue;
            var route = path(u, dest, parked);
            if (route == null) continue;
            // Commit only a reachable slot. A unit already parked there should not turn.
            u.stop();
            u.pivot = pivot;
            if (pivot == null || u.x != dest.x + .5 || u.z != dest.z + .5) u.route.addAll(route);
            reserve(taken, dest, u.tank ? 2 : 1);
            assigned++;
        }
        return assigned;
    }

    /** Advance a short step. Armor has priority in motion. Ties use the stable unit index. */
    public void tick(double dt) {
        for (int i = 0; i < units.length; i++) {
            Unit u = units[i];
            Cell next = u.route.peek();
            if (next == null) continue;
            double dx = next.x + .5 - u.x, dz = next.z + .5 - u.z, range = Math.hypot(dx, dz);
            double heading = Math.atan2(dz, dx);
            double delta = Math.IEEEremainder(heading - u.angle, 2 * Math.PI);
            // Count turning time too. Repeated course corrections used to freeze this timer.
            u.waypointTime += dt;
            u.angle =
                    u.tank ? u.angle + Math.clamp(delta, -TURN_RATE * dt, TURN_RATE * dt) : heading;
            if (u.tank && Math.abs(delta) > ROLLING_ANGLE && range > .01) continue;
            double travel = Math.min(range, u.speed * dt);
            double vx = travel * Math.cos(heading), vz = travel * Math.sin(heading);
            u.yielding = false;
            // Limit repeated sidestepping near crowded destinations. Keep terrain checks below.
            double avoidanceLimit = u.tank ? .55 : 1.2;
            for (int j = 0; u.waypointTime < avoidanceLimit && j < units.length; j++)
                if (i != j) {
                    Unit other = units[j];
                    double rx = u.x - other.x, rz = u.z - other.z, dist = Math.hypot(rx, rz);
                    double safe = u.radius + other.radius + .12;
                    if (dist >= safe + travel || rx * vx + rz * vz >= 0) continue;
                    // Armor can steer around moving infantry without waiting for them to stop.
                    boolean parked = other.route.isEmpty();
                    if (parked || (other.tank != u.tank ? other.tank : j < i)) {
                        u.yielding = true;
                        u.wait += dt;
                        if (u.wait < (u.tank ? .08 : .22)) {
                            vx = vz = 0;
                            break;
                        }
                    }
                    // Push to the right of travel. Opposing traffic separates naturally.
                    double gain = Math.min(1, Math.max(.35, (safe + travel - dist) * 3));
                    if (u.tank && !other.tank && !parked) gain *= .4;
                    vx = vx * (1 - .65 * gain) - Math.sin(heading) * travel * gain;
                    vz = vz * (1 - .65 * gain) + Math.cos(heading) * travel * gain;
                }
            if (!u.yielding) u.wait = 0;
            // Multiple neighbors may add several lateral impulses. Cap actual displacement.
            double length = Math.hypot(vx, vz);
            if (length > travel) {
                vx *= travel / length;
                vz *= travel / length;
            }
            Cell candidate = new Cell((int) Math.floor(u.x + vx), (int) Math.floor(u.z + vz));
            if (!step(u.cell(), candidate, u.tank)
                    || Math.hypot(u.x + vx - next.x - .5, u.z + vz - next.z - .5) > 1.65) {
                // Soft fallback keeps a narrow passage from deadlocking.
                vx = travel * Math.cos(heading);
                vz = travel * Math.sin(heading);
                candidate = new Cell((int) Math.floor(u.x + vx), (int) Math.floor(u.z + vz));
                if (!step(u.cell(), candidate, u.tank)) {
                    u.stop();
                    continue;
                }
            }
            u.x += vx;
            u.z += vz;
            u.step += Math.hypot(vx, vz);
            u.y = map.height(candidate.x, candidate.z);
            if (Math.hypot(u.x - next.x - .5, u.z - next.z - .5) < (u.tank ? 1e-8 : .065)) {
                u.x = next.x + .5;
                u.z = next.z + .5;
                u.route.removeFirst();
                u.wait = u.waypointTime = 0;
                u.yielding = false;
            }
        }
    }
}
