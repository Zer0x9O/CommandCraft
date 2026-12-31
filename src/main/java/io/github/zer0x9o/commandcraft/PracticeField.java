package io.github.zer0x9o.commandcraft;

/** Disposable training markers on the horizontal plane through the preview origin. */
public final class PracticeField {
    /** Labels for the cursor and preview message. No server command is emitted. */
    public enum Order {
        SELECT,
        MOVE,
        ATTACK,
        BUILD,
        REPAIR,
        HARVEST
    }

    /** Friendly IDs 0 to 5 precede four inspectable targets at indices 6 to 9. */
    public static final int FRIENDS = 6, COUNT = 10;

    // Offsets in blocks relative to the exercise origin, ordered by stable marker ID.
    private final double[] right = {-6, -2, 2, 6, -2, 2, -8, -3, 3, 8};
    private final double[] forward = {-2, -2, -2, -2, -6, -6, 5, 5, 5, 5};
    // Projection writes scaled GUI coordinates. Group slots store copies of selection bits.
    private final int[] x = new int[COUNT], y = new int[COUNT], groups = new int[10];
    private int selected, visible;
    // Inspection is separate from the bit mask of units that receive orders.
    private int target = -1;

    /** No world entities or resources are created. */
    public PracticeField() {}

    /**
     * Project fixed positions with the same heading and pitch as the camera.
     *
     * @param rig active camera offsets and zoom
     * @param lift pivot height above the marker plane in blocks
     * @param fov vertical field of view in degrees
     * @param width scaled screen width
     * @param height scaled screen height
     */
    public void project(CameraRig rig, double lift, double fov, int width, int height) {
        // Use the vertical field of view in radians to derive a focal length in GUI pixels.
        double focal = height / (2 * Math.tan(Math.toRadians(fov / 2)));
        visible = 0;
        for (int i = 0; i < COUNT; i++) {
            double across = right[i] + (rig.x() + rig.z()) * Math.sqrt(.5);
            double ahead = forward[i] + (rig.x() - rig.z()) * Math.sqrt(.5);
            double depth = rig.distance() + ahead * VisibilityMath.COS + lift * VisibilityMath.SIN;
            // Reject points behind the eye and avoid division near the projection plane.
            if (depth < 1) continue;
            x[i] = (int) Math.round(width * .5 + focal * across / depth);
            y[i] =
                    (int)
                            Math.round(
                                    height * .5
                                            - focal
                                                    * (ahead * VisibilityMath.SIN
                                                            - lift * VisibilityMath.COS)
                                                    / depth);
            if (x[i] >= 0 && x[i] < width && y[i] >= 0 && y[i] < height) visible |= 1 << i;
        }
    }

    /** Replace the six friendly hit positions with projected moving models. */
    public void locate(int i, int px, int py, boolean onScreen) {
        if (i == 0) visible = 0;
        x[i] = px;
        y[i] = py;
        if (onScreen) visible |= 1 << i;
    }

    /**
     * Find the closest visible icon within its hit area.
     *
     * @param px horizontal pointer position
     * @param py vertical pointer position
     * @return closest visible marker index or -1 for empty ground
     */
    public int hit(double px, double py) {
        int match = -1;
        double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i < COUNT; i++) {
            double dx = x[i] - Math.floor(px), dy = y[i] - Math.floor(py);
            // Allow six pixels on either side plus one for tolerance to cover every corner.
            if (Math.abs(dx) > 7 || Math.abs(dy) > 7) continue;
            double d = dx * dx + dy * dy;
            if (visible(i) && d < best) {
                best = d;
                match = i;
            }
        }
        return match;
    }

    /**
     * Shift toggles one unit or extends a type selection to matching visible units.
     *
     * @param i hit index or -1 for empty ground
     * @param shift whether Shift was held at press time
     * @param twice whether the same marker was double clicked
     */
    public void click(int i, boolean shift, boolean twice) {
        target = i >= FRIENDS && i < COUNT && visible(i) ? i : -1;
        if (target >= 0) return;
        if (i < 0 || i >= FRIENDS || !visible(i)) {
            if (!shift) selected = 0;
            return;
        }
        // Bits 0 to 3 represent infantry (15), bits 4 to 5 tanks (48). Type selection excludes offscreen
        // units.
        int mask = twice ? visible & (i < 4 ? 15 : 48) : 1 << i;
        // Holding Shift while clicking twice adds a whole type. Holding Shift while clicking once flips only the chosen bit.
        selected = !shift ? mask : twice ? selected | mask : selected ^ mask;
    }

    /**
     * Support drags in either direction. Only friendly markers are selectable.
     *
     * @param ax starting X
     * @param ay starting Y
     * @param bx ending X
     * @param by ending Y
     * @param shift whether to keep previously selected units
     */
    public void box(double ax, double ay, double bx, double by, boolean shift) {
        target = -1;
        if (!shift) selected = 0;
        for (int i = 0; i < FRIENDS; i++) {
            if (visible(i)
                    && x[i] >= Math.min(ax, bx)
                    && x[i] <= Math.max(ax, bx)
                    && y[i] >= Math.min(ay, by)
                    && y[i] <= Math.max(ay, by)) selected |= 1 << i;
        }
    }

    /**
     * Store a snapshot with Ctrl or recall the slot, optionally adding with Shift.
     *
     * @param slot number key from 0 through 9
     * @param save true to save, false to recall
     * @param shift whether to merge on recall
     */
    public void group(int slot, boolean save, boolean shift) {
        if (save) groups[slot] = selected;
        else selected = (shift ? selected : 0) | groups[slot];
    }

    /**
     * Hover and right click share one context resolver.
     *
     * @param i marker under the cursor or -1 for terrain
     * @return context action without changing the selection
     */
    public Order order(int i) {
        // Hover can explain a target even before the player selects a squad.
        if (i < FRIENDS) return i < 0 && selected != 0 ? Order.MOVE : Order.SELECT;
        return switch (i) {
            case 6 -> Order.ATTACK;
            case 7 -> Order.BUILD;
            case 8 -> Order.REPAIR;
            case 9 -> Order.HARVEST;
            default -> Order.SELECT;
        };
    }

    /**
     * Resolve a right click independently of the last inspected marker.
     *
     * @param i right clicked marker or -1 for terrain
     * @return action to display after updating inspection focus
     */
    public Order preview(int i) {
        target = i >= FRIENDS && i < COUNT && visible(i) ? i : -1;
        return order(i);
    }

    /**
     * @return inspected target index, or -1 when no target is highlighted
     */
    public int target() {
        return target;
    }

    /**
     * @param i marker index from 0 through 9
     * @return horizontal GUI coordinate
     */
    public int x(int i) {
        return x[i];
    }

    /**
     * @param i marker index from 0 through 9
     * @return vertical GUI coordinate
     */
    public int y(int i) {
        return y[i];
    }

    /**
     * @param i marker index from 0 through 9
     * @return whether the projected center is on screen
     */
    public boolean visible(int i) {
        return (visible & (1 << i)) != 0;
    }

    /**
     * @param i marker index from 0 through 9
     * @return whether a friendly marker is selected
     */
    public boolean selected(int i) {
        return (selected & (1 << i)) != 0;
    }

    /**
     * @return number of selected friendlies
     */
    public int count() {
        return Integer.bitCount(selected);
    }
}
