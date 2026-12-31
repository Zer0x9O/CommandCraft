package io.github.zer0x9o.commandcraft;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

/** Isolated client movement sandbox. Discarded completely when the preview ends. */
final class MovementDrill {
    private final PracticeField selected = new PracticeField();
    private final FieldView view = new FieldView();
    private final OutdoorMap terrain;
    private final Maneuvers world;
    private boolean box, shiftClick, twice, leftShift, rightShift;
    private int previous = -1, panel, width, height;
    private double ax, ay, elapsed;
    private String message = "Select units   Right click ground";
    private long until = System.nanoTime() + 3_000_000_000L;

    /** Deploy around the player's column, preserving the original world. */
    MovementDrill(Minecraft game) {
        var p = game.player.blockPosition();
        terrain = new OutdoorMap(game.level, p.getX(), p.getZ());
        world = new Maneuvers(terrain, p.getX(), p.getZ());
    }

    /** Simulate at 60 steps per second on the same thread as pointer commands. */
    void update(double dt) {
        elapsed += dt;
        while (elapsed >= 1. / 60) {
            world.tick(1. / 60);
            elapsed -= 1. / 60;
        }
    }

    /** Submit models relative to the render camera rather than the player. */
    void submit(LevelSubmitContext ctx) {
        for (int i = 0; i < 6; i++) VoxelUnits.submit(ctx, world.units[i], selected.selected(i));
    }

    /** Suppress edge scrolling during box selection or panel interaction. */
    boolean captured(double y) {
        return box || (panel > 0 && y >= panel && y < height - 3);
    }

    /** Clear held modifiers after focus changes. */
    void cancel() {
        box = leftShift = rightShift = false;
    }

    /** Show a brief order response above the panel. */
    private void note(String text) {
        message = text;
        until = System.nanoTime() + 1_900_000_000L;
    }

    /** Track either Shift independently so releasing one does not hide paths prematurely. */
    boolean modifier(int key, boolean pressed) {
        if (key == InputConstants.KEY_LSHIFT) leftShift = pressed;
        else if (key == InputConstants.KEY_RSHIFT) rightShift = pressed;
        else return false;
        return true;
    }

    /** The F key and panel button both regroup the current idle squad. */
    void formation() {
        var modes = Maneuvers.Formation.values();
        world.formation = modes[(world.formation.ordinal() + 1) % modes.length];
        int accepted = world.regroup(selected);
        if (accepted < 0) note(world.formation + " on next move");
        else if (accepted == 0) note("No open slots");
        else note(world.formation + "   " + accepted + " / " + selected.count() + " assigned");
    }

    /** Halt selected units, keeping the current formation setting. */
    void halt() {
        for (int i = 0; i < 6; i++) if (selected.selected(i)) world.units[i].stop();
        note("Stopped   " + selected.count());
    }

    /** Reuse the existing ten group slots and selection rules. */
    void group(int digit, boolean save, boolean shift) {
        selected.group(digit, save, shift);
        note("Group " + digit + (save ? " saved" : " recalled"));
    }

    /** Intercept only direct control clicks, preserving middle drag for the camera. */
    void press(MouseButtonEvent e, boolean doubleClick) {
        if (e.y() >= panel) {
            if (e.isLeftMouse() && e.x() >= width - 100 && e.y() < height - 3) {
                if (e.y() < panel + 22) formation();
                else halt();
            }
            return;
        }
        if (e.isLeftMouse()) {
            box = true;
            ax = e.x();
            ay = e.y();
            shiftClick = e.hasShiftDown();
            twice = doubleClick && selected.hit(ax, ay) == previous;
        } else if (e.isRightMouse()) {
            box = false;
            if (selected.count() == 0) {
                note("Select infantry or tanks first");
                return;
            }
            var cell = view.pick(e.x(), e.y(), terrain);
            if (cell == null) {
                note("Choose reachable dry ground");
                return;
            }
            int accepted = world.move(selected, cell);
            note(
                    accepted == 0
                            ? "No route found"
                            : accepted + " / " + selected.count() + " moving");
        }
    }

    /** A short click selects a model. Larger movements define a selection rectangle. */
    void release(MouseButtonEvent e) {
        if (!box) return;
        box = false;
        if (Math.hypot(e.x() - ax, e.y() - ay) < 4) {
            previous = selected.hit(ax, ay);
            selected.click(previous, shiftClick, twice);
        } else {
            previous = -1;
            selected.box(ax, ay, e.x(), e.y(), shiftClick);
        }
        until = Long.MIN_VALUE;
    }

    /** Project a waypoint to a dot or a destination mark with four corners. */
    private void waypoint(GuiGraphicsExtractor g, Maneuvers.Cell cell, boolean last) {
        double x = cell.x() + .5, z = cell.z() + .5, y = terrain.height(cell.x(), cell.z()) + .12;
        double depth = view.depth(x, y, z);
        if (depth < 1) return;
        int px = view.screenX(x, z, depth), py = view.screenY(x, y, z, depth);
        if (px < 0 || px >= width || py < 0 || py >= panel) return;
        if (last) g.outline(px - 4, py - 4, 9, 9, 0xffffcd65);
        else g.fill(px - 1, py - 1, px + 1, py + 1, 0xff98ffe6);
    }

    /** Compact portraits use the same helmet stripe and turret silhouettes as the models. */
    private void portrait(GuiGraphicsExtractor g, int x, int y, boolean tank) {
        g.fill(x, y, x + 21, y + 21, 0xff223439);
        if (tank) {
            g.fill(x + 2, y + 12, x + 19, y + 17, 0xff0e171d);
            g.fill(x + 2, y + 9, x + 19, y + 14, 0xff859963);
            g.fill(x + 5, y + 5, x + 13, y + 10, 0xffa4b371);
            g.fill(x + 12, y + 6, x + 20, y + 8, 0xffc5ce9c);
            g.fill(x + 6, y + 5, x + 8, y + 10, 0xff66bcff);
        } else {
            g.fill(x + 3, y + 13, x + 18, y + 20, 0xff697c40);
            g.fill(x + 6, y + 6, x + 15, y + 14, 0xffc49874);
            g.fill(x + 6, y + 8, x + 15, y + 11, 0xff12252b);
            g.fill(x + 4, y + 3, x + 17, y + 8, 0xff93a564);
            g.fill(x + 4, y + 6, x + 17, y + 7, 0xff69e6c8);
        }
    }

    /** Summarize current selection with health, movement, speed and clickable orders. */
    private void panel(GuiGraphicsExtractor g, Font font) {
        g.fill(0, panel, width, height, 0xf109161c);
        g.fill(0, panel, width, panel + 1, 0xff66cbbd);
        int n = 0, tanks = 0, moving = 0, hp = 0, first = -1;
        for (int i = 0; i < 6; i++)
            if (selected.selected(i)) {
                var u = world.units[i];
                if (first < 0) first = i;
                if (u.tank) tanks++;
                if (!u.route.isEmpty()) moving++;
                hp += u.hp;
                portrait(g, 6 + 23 * (n % 3), panel + 3 + 22 * (n / 3), u.tank);
                n++;
            }
        int left = n == 0 ? 8 : 79;
        String name =
                n == 0
                        ? "Maneuvers   /   4 infantry + 2 tanks"
                        : n == 1
                                ? (tanks == 1 ? "Tank" : "Infantry")
                                        + "   "
                                        + world.units[first].action()
                                : (n - tanks) + " infantry   " + tanks + " tanks";
        String stats =
                n == 0
                        ? "Click or drag to select"
                        : hp
                                + " HP   "
                                + (n == 1
                                        ? world.units[first].speed + " blocks/s"
                                        : moving + " moving");
        String commands = n == 0 ? "Shift paths   M exit" : "RMB move   Shift paths";
        g.text(font, name, left, panel + 6, 0xffdafff1);
        g.text(font, stats, left, panel + 19, 0xff8bdf9a);
        g.text(font, commands, left, panel + 32, 0xffadc6d1);
        g.fill(width - 100, panel + 3, width - 5, panel + 22, 0xff204945);
        g.fill(width - 100, panel + 25, width - 5, panel + 44, 0xff303e48);
        g.text(font, "F   " + world.formation, width - 94, panel + 9, 0xff93ffda);
        g.text(font, "H   STOP", width - 94, panel + 31, 0xffffcf87);
        if (System.nanoTime() < until)
            g.centeredText(font, message, width / 2, panel - 13, 0xffffedb1);
    }

    /**
     * Project the same unit positions used in the 3D pass. Movement remains active during
     * selection.
     */
    void draw(GuiGraphicsExtractor g, Font font, Minecraft game, int w, int h, int mx, int my) {
        width = w;
        height = h;
        panel = h - 47;
        var camera = game.gameRenderer.mainCamera();
        var eye = camera.position();
        view.set(eye.x, eye.y, eye.z, w, h, camera.getFov());
        for (int i = 0; i < 6; i++) {
            var u = world.units[i];
            double d = view.depth(u.x, u.y + .9, u.z);
            int x = view.screenX(u.x, u.z, Math.max(d, 1)),
                    y = view.screenY(u.x, u.y + .9, u.z, Math.max(d, 1));
            boolean visible = d > 1 && x >= 0 && x < w && y >= 0 && y < panel;
            selected.locate(i, x, y, visible);
            if (!selected.selected(i)) continue;
            if (visible) {
                int top = y - (int) Math.max(7, h * .5 / d);
                g.fill(x - 10, top - 1, x + 10, top + 3, 0xff0c1917);
                g.fill(x - 9, top, x + 9, top + 2, 0xff69fa8d);
            }
            if (!u.route.isEmpty()) {
                if (leftShift || rightShift) for (var point : u.route) waypoint(g, point, false);
                waypoint(g, u.route.getLast(), true);
            }
        }
        if (box) {
            int x = Math.min((int) ax, mx), y = Math.min((int) ay, my);
            int sw = Math.abs((int) ax - mx), sh = Math.abs((int) ay - my);
            if (sw > 1 && sh > 1) {
                g.fill(x, y, x + sw, y + sh, 0x3066ffd6);
                g.outline(x, y, sw, sh, 0xff7affe0);
            }
        }
        g.requestCursor(
                my >= panel || selected.hit(mx, my) >= 0
                        ? CursorTypes.POINTING_HAND
                        : CursorTypes.CROSSHAIR);
        panel(g, font);
    }
}
