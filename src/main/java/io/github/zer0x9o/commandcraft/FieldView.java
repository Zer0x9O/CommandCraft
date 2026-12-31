package io.github.zer0x9o.commandcraft;

/** Shared perspective transform for command picking, selection and tactical overlays. */
public final class FieldView {
    private static final double D = Math.sqrt(.5);
    private double x, y, z, focal, cx, cy;

    /** Update the eye and vertical field of view once per display frame. */
    public void set(double x, double y, double z, int width, int height, double fov) {
        this.x = x;
        this.y = y;
        this.z = z;
        cx = width * .5;
        cy = height * .5;
        focal = cy / Math.tan(Math.toRadians(fov * .5));
    }

    /** Signed distance along the forward direction. */
    public double depth(double wx, double wy, double wz) {
        return (wz - z - wx + x) * VisibilityMath.SIDE - (wy - y) * VisibilityMath.SIN;
    }

    /** Horizontal screen coordinate for a point with known depth. */
    public int screenX(double wx, double wz, double depth) {
        return (int) Math.round(cx - focal * D * (wx - x + wz - z) / depth);
    }

    /** Vertical screen coordinate for a point with known depth. */
    public int screenY(double wx, double wy, double wz, double depth) {
        return (int)
                Math.round(
                        cy
                                - focal
                                        * ((wz - z - wx + x) * D * VisibilityMath.SIN
                                                + (wy - y) * VisibilityMath.COS)
                                        / depth);
    }

    /** Trace from the eye to the first exposed surface under the pointer. */
    public Maneuvers.Cell pick(double px, double py, Maneuvers.Terrain map) {
        double side = (px - cx) / focal, up = (cy - py) / focal;
        double f = VisibilityMath.COS + up * VisibilityMath.SIN;
        double dx = -D * (f + side),
                dz = D * (f - side),
                dy = -VisibilityMath.SIN + up * VisibilityMath.COS;
        if (dy >= 0) return null;
        for (double t = .1; t < 190; t += .125) {
            int bx = (int) Math.floor(x + t * dx), bz = (int) Math.floor(z + t * dz);
            int h = map.height(bx, bz);
            if (h != Maneuvers.WALL && y + t * dy <= h) {
                if (y + t * dy < h - 1.25) return null;
                return new Maneuvers.Cell(bx, bz);
            }
        }
        return null;
    }
}
