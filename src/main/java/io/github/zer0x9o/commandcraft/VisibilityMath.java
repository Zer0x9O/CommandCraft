package io.github.zer0x9o.commandcraft;

/** Geometry with a heading of 45 degrees and a pitch of 50 degrees shared by terrain and markers. */
public final class VisibilityMath {
    /** Vertical component of the unit vector from the pivot to the camera. */
    public static final double SIN = Math.sin(Math.toRadians(CameraRig.PITCH));

    /** Horizontal magnitude at the fixed camera pitch. */
    public static final double COS = Math.cos(Math.toRadians(CameraRig.PITCH));

    /** Absolute X and Z components for the diagonal heading. */
    public static final double SIDE = COS * Math.sqrt(.5);

    /** Static geometry only. */
    private VisibilityMath() {}

    /**
     * Keep the camera above the highest obstruction while easing downward after it passes.
     *
     * @param requested desired elevation
     * @param previous previous smoothed elevation
     * @param floor minimum elevation allowed by terrain
     * @param dt elapsed seconds
     * @return elevation respecting the hard minimum
     */
    public static double safeY(double requested, double previous, double floor, double dt) {
        double smooth = requested + (previous - requested) * Math.exp(-8 * dt);
        return Math.max(Math.max(requested, floor), smooth);
    }

    /**
     * Return whether a leaf center intersects the expanded line of sight.
     *
     * @param dx eastward offset from mask origin
     * @param dy vertical offset from mask origin
     * @param dz southward offset from mask origin
     * @param length distance from pivot to camera in blocks
     * @return whether the block center lies inside the foliage mask
     */
    public static boolean inside(double dx, double dy, double dz, double length) {
        // Clamp the dot product to the finite segment so leaves behind the eye stay visible outside
        // the end cap.
        double along = Math.clamp(SIDE * (dx - dz) + SIN * dy, 0, length);
        double x = dx - SIDE * along, y = dy - SIN * along, z = dz + SIDE * along;
        // Allow for the quantized origin and the visible neighborhood of the target.
        double radius = 8 + .10 * (length - along);
        return x * x + y * y + z * z <= radius * radius;
    }
}
