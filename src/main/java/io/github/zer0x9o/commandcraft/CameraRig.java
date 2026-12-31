package io.github.zer0x9o.commandcraft;

/** Camera geometry independent of rendering. All lengths use blocks and times use seconds. */
public final class CameraRig {
    /** Heading and downward tilt in degrees, shared with projection and diagnostics. */
    public static final float YAW = 45, PITCH = 50;

    /** Maximum horizontal distance from the player to the pivot, in blocks. */
    private static final double LIMIT = 128;

    // Both horizontal axes have magnitude 1/sqrt(2) at 45 degrees.
    private static final double DIAGONAL = Math.sqrt(.5);
    private static final double PAN_SPEED = 14;
    private double x, z, distance, target, measured;

    /** Start centered above the player. */
    public CameraRig() {
        reset();
    }

    /** Home clears the last speed readout and restores default framing. */
    public void reset() {
        x = z = measured = 0;
        distance = target = 28;
    }

    /**
     * Positive wheel movement zooms in.
     *
     * @param steps signed wheel delta, positive toward the terrain
     */
    public void scroll(double steps) {
        target = Math.clamp(target - steps * 3, 16, 56);
    }

    /**
     * Use full speed on every active frame, including starts and reversals.
     *
     * @param right signed horizontal input, positive toward screen right
     * @param forward signed vertical input, positive toward screen top
     * @param seconds elapsed wall time in seconds, capped at 50 ms
     */
    public void advance(int right, int forward, double seconds) {
        double dt = Math.clamp(seconds, 0, .05);
        double length = Math.hypot(right, forward);
        measured = 0;
        if (length > 0 && dt > 0) {
            // Normalization keeps diagonal panning at the same speed as a single axis.
            double stride = PAN_SPEED * dt / length;
            double oldX = x, oldZ = z;
            pan(right * stride, forward * stride);
            // Measure actual displacement after the map clamp, excluding wheel and drag.
            measured = Math.hypot(x - oldX, z - oldZ) / dt;
        }
        // Only zoom is smoothed. Key and edge movement stop on the first idle frame.
        distance += (target - distance) * (1 - Math.exp(-12 * dt));
    }

    /**
     * Move the pivot opposite the grabbed terrain in blocks relative to the screen.
     *
     * @param dx horizontal pointer movement in GUI pixels
     * @param dy vertical pointer movement in GUI pixels
     * @param viewportHeight scaled viewport height in GUI pixels
     */
    public void drag(double dx, double dy, int viewportHeight) {
        double scale = 1.4 * distance / Math.max(1, viewportHeight);
        pan(-dx * scale, dy * scale / Math.sin(Math.toRadians(PITCH)));
    }

    /** Resolve screen axes into world coordinates and clamp both drag and key movement. */
    private void pan(double right, double forward) {
        x -= DIAGONAL * (right + forward);
        z += DIAGONAL * (forward - right);
        // Scale both coordinates together to preserve direction at the circular boundary.
        double factor = LIMIT / Math.max(LIMIT, Math.hypot(x, z));
        x *= factor;
        z *= factor;
    }

    /**
     * Return an edge direction only inside the visible window.
     *
     * @param pos cursor coordinate along one axis
     * @param extent size of that axis in GUI pixels
     * @return negative one at the leading edge, one at the trailing edge, otherwise zero
     */
    public static int edge(double pos, int extent) {
        if (pos < 0 || pos >= extent || extent < 16) return 0;
        return pos < 6 ? -1 : pos >= extent - 6 ? 1 : 0;
    }

    /**
     * @return eastward displacement from the player
     */
    public double x() {
        return x;
    }

    /**
     * @return southward displacement from the player
     */
    public double z() {
        return z;
    }

    /**
     * @return distance along the viewing ray
     */
    public double distance() {
        return distance;
    }

    /**
     * @return keyboard or edge movement in blocks per second over the most recent frame
     */
    public double panSpeed() {
        return measured;
    }
}
