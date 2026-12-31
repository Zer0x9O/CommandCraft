package io.github.zer0x9o.commandcraft;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Untextured, shaded cuboids in world space. Local +X is the unit's forward axis. */
final class VoxelUnits {
    // Bit 0 selects east, bit 1 top and bit 2 south. Each group winds outward.
    private static final int[][] FACES = {
        {2, 6, 7, 3}, {0, 1, 5, 4}, {1, 3, 7, 5}, {0, 4, 6, 2}, {4, 5, 7, 6}, {0, 2, 3, 1}
    };
    private static final int[] LIGHT = {100, 40, 78, 62, 88, 68};
    private final PoseStack.Pose pose;
    private final VertexConsumer out;
    private final double x, y, z, cos, sin;

    /** Capture one transform relative to the camera at submission time. */
    private VoxelUnits(
            PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, double angle) {
        this.pose = pose;
        this.out = out;
        this.x = x;
        this.y = y;
        this.z = z;
        cos = Math.cos(angle);
        sin = Math.sin(angle);
    }

    /** Send one geometry batch for each actor. Deferred callbacks capture only immutable values. */
    static void submit(LevelSubmitContext ctx, Maneuvers.Unit u, boolean selected) {
        var eye = ctx.levelState().cameraRenderState.pos;
        double x = u.x - eye.x, y = u.y - eye.y, z = u.z - eye.z, angle = u.angle;
        boolean tank = u.tank;
        double gait = u.route.isEmpty() ? 0 : Math.sin(u.step * 5) * .13;
        ctx.submitNodeCollector()
                .submitCustomGeometry(
                        ctx.poseStack(),
                        RenderTypes.debugQuads(),
                        (pose, out) -> {
                            var model = new VoxelUnits(pose, out, x, y, z, angle);
                            if (selected) model.circle(tank ? 1.76 : .76);
                            if (tank) model.tank();
                            else model.soldier(gait);
                        });
    }

    /** Rotate one local point around the vertical axis, then apply the supplied pose. */
    private void vertex(double a, double b, double c, int color) {
        out.addVertex(
                        pose,
                        (float) (x + a * cos - c * sin),
                        (float) (y + b),
                        (float) (z + a * sin + c * cos))
                .setColor(color);
    }

    /** Flat shading keeps small silhouettes readable at the furthest zoom. */
    private void box(
            double a, double b, double c, double length, double height, double width, int rgb) {
        for (int f = 0; f < 6; f++) {
            int l = LIGHT[f];
            int color =
                    0xff000000
                            | (((rgb >> 16) & 255) * l / 100 << 16)
                            | (((rgb >> 8) & 255) * l / 100 << 8)
                            | (rgb & 255) * l / 100;
            for (int v : FACES[f])
                vertex(
                        a + ((v & 1) == 0 ? 0 : length),
                        b + ((v & 2) == 0 ? 0 : height),
                        c + ((v & 4) == 0 ? 0 : width),
                        color);
        }
    }

    /** Helmet, visor, vest, backpack, boots and alternating leg stride. */
    private void soldier(double gait) {
        for (int i = 0; i < 2; i++) {
            double side = i == 0 ? -.26 : .03, stride = i == 0 ? gait : -gait;
            box(-.14 + stride, .04, side, .28, .64, .23, 0x465647);
            box(-.14 + stride, 0, side, .37, .2, .23, 0x20282a);
        }
        box(-.23, .65, -.31, .48, .7, .62, 0x839457);
        box(-.4, .79, -.24, .2, .53, .48, 0x465943);
        box(-.2, 1.35, -.23, .44, .36, .46, 0xb89474);
        box(-.29, 1.59, -.31, .63, .28, .62, 0x647844);
        box(.23, 1.46, -.22, .04, .13, .44, 0x162a32);
        box(.04, 1.01, -.42, .38, .24, .84, 0x647844);
        box(.26, 1.19, -.4, .82, .13, .14, 0x2a3035);
        box(-.15, 1.27, -.33, .27, .09, .66, 0x57dfce);
    }

    /** Twin tracks, raised armor, mantlet, gun tube, hatch and identification band. */
    private void tank() {
        for (double side : new double[] {-.99, .55}) {
            box(-1.36, .02, side, 2.72, .6, .44, 0x283239);
            box(-1.32, .61, side, 2.64, .14, .44, 0x5b7058);
            for (int i = 0; i < 5; i++)
                box(-1.22 + i * .5, .14, side - .025, .37, .33, .49, 0x536164);
        }
        box(-1.34, .36, -.72, 2.72, .56, 1.44, 0x738555);
        box(-1.15, .92, -.6, 2.25, .14, 1.2, 0x96a469);
        box(-.72, 1.06, -.56, 1.41, .55, 1.12, 0x687e50);
        box(-.56, 1.61, -.34, .57, .13, .61, 0x3a5140);
        box(.54, 1.18, -.22, .31, .37, .44, 0x394338);
        box(.83, 1.28, -.09, 1.38, .18, .18, 0x566344);
        box(2.12, 1.24, -.13, .3, .26, .26, 0x263437);
        box(.12, 1.61, -.53, .2, .03, 1.06, 0x65bfff);
    }

    /** A narrow annulus just above the unit's ground contact. */
    private void circle(double radius) {
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI / 16, b = (i + 1) * Math.PI / 16;
            int green = 0xff65ff87;
            vertex(Math.cos(a) * radius, .06, Math.sin(a) * radius, green);
            vertex(Math.cos(a) * (radius - .105), .06, Math.sin(a) * (radius - .105), green);
            vertex(Math.cos(b) * (radius - .105), .06, Math.sin(b) * (radius - .105), green);
            vertex(Math.cos(b) * radius, .06, Math.sin(b) * radius, green);
        }
    }
}
