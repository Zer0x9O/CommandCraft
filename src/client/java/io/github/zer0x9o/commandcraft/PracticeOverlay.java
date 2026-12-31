package io.github.zer0x9o.commandcraft;

import com.mojang.blaze3d.platform.cursor.CursorTypes;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

/** Temporary unit symbols and order previews. Never sends a server command. */
final class PracticeOverlay {
    // Parallel tables use the same marker ordering as PracticeField.
    private static final String[] SYMBOLS = {"I", "I", "I", "I", "T", "T", "X", "B", "+", "$"};
    private static final int[] COLORS = {
        0xff65ebd0,
        0xff65ebd0,
        0xff65ebd0,
        0xff65ebd0,
        0xff86bcff,
        0xff86bcff,
        0xffff7769,
        0xffe6bb76,
        0xffa3ed94,
        0xffffdc64
    };
    private static final String[] NAMES = {
        "Infantry",
        "Infantry",
        "Infantry",
        "Infantry",
        "Tank",
        "Tank",
        "Enemy",
        "Build site",
        "Damaged site",
        "Resource"
    };
    private final PracticeField field = new PracticeField();
    // NaN defers plane placement until the first frame has a terrain elevation.
    private double origin = Double.NaN;
    private boolean selecting, add, twice;
    private int previousHit = -1;
    private double ax, ay;
    private String notice = "Practice   I Infantry   T Tank";
    private long until = System.nanoTime() + 2_000_000_000L;

    /** Keep the marker plane fixed while camera elevation changes. */
    PracticeOverlay() {}

    /**
     * @return whether edge movement should pause during a drag
     */
    boolean selecting() {
        return selecting;
    }

    /** Discard an interrupted box on focus loss. */
    void cancel() {
        selecting = false;
    }

    /** Display a short RTS notification without opening an additional screen. */
    private void notifyPlayer(String message) {
        notice = message;
        until = System.nanoTime() + 2_400_000_000L;
    }

    /** Store or recall a selection and show the result. */
    void group(int digit, boolean save, boolean shift) {
        field.group(digit, save, shift);
        notifyPlayer(
                "Group "
                        + digit
                        + (save ? " saved   " : " recalled   ")
                        + field.count()
                        + " units");
    }

    /** Begin a selection or acknowledge an order preview on right click. */
    void press(MouseButtonEvent event, boolean doubleClick) {
        if (event.isLeftMouse()) {
            ax = event.x();
            ay = event.y();
            add = event.hasShiftDown();
            // Two quick clicks on different icons must not trigger type selection.
            twice = doubleClick && previousHit == field.hit(ax, ay);
            selecting = true;
        } else if (event.isRightMouse()) {
            cancel();
            int hit = field.hit(event.x(), event.y());
            var order = field.preview(hit);
            if (hit >= 0 && hit < PracticeField.FRIENDS)
                notifyPlayer(NAMES[hit] + "   Left click to select");
            else if (field.count() == 0)
                notifyPlayer((hit >= 0 ? order + "   " : "") + "Select I or T first");
            else notifyPlayer("Preview   " + order + "   " + field.count() + " selected");
        }
    }

    /** Treat small hand movements as clicks. */
    void release(MouseButtonEvent event) {
        if (!selecting) return;
        selecting = false;
        until = Long.MIN_VALUE; // Clear stale instructions as soon as selection changes.
        if (Math.hypot(event.x() - ax, event.y() - ay) < 4) {
            previousHit = field.hit(ax, ay);
            field.click(previousHit, add, twice);
        } else {
            previousHit = -1;
            field.box(ax, ay, event.x(), event.y(), add);
        }
    }

    /** Paint selectable symbols, box and a cursor badge beside the native pointer. */
    void draw(
            GuiGraphicsExtractor g,
            Font font,
            CameraRig rig,
            double ground,
            double fov,
            int width,
            int height,
            int mx,
            int my,
            boolean dragging) {
        if (Double.isNaN(origin)) origin = ground;
        field.project(rig, ground - origin, fov, width, height);
        for (int i = 0; i < PracticeField.COUNT; i++) {
            if (!field.visible(i)) continue;
            int x = field.x(i), y = field.y(i);
            g.fill(x - 6, y - 6, x + 7, y + 7, 0xee0a1a1f);
            g.outline(x - 6, y - 6, 13, 13, COLORS[i]);
            g.centeredText(font, SYMBOLS[i], x, y - 4, COLORS[i]);
            // Amber frame identifies the target without suggesting it joined the squad.
            if (field.target() == i) g.outline(x - 8, y - 8, 17, 17, 0xffffce60);
            if (field.selected(i)) {
                g.outline(x - 8, y - 8, 17, 17, 0xffffffff);
                g.fill(x - 6, y + 10, x + 7, y + 12, 0xff66f5b0);
            }
        }
        if (selecting) {
            int left = Math.min((int) ax, mx), top = Math.min((int) ay, my);
            int w = Math.abs((int) ax - mx), h = Math.abs((int) ay - my);
            if (w + h >= 4) {
                g.fill(left, top, left + w, top + h, 0x3066ffd6);
                g.outline(left, top, Math.max(1, w), Math.max(1, h), 0xff77ffdb);
            }
        }
        int hover = field.hit(mx, my);
        var order = field.order(hover);
        g.requestCursor(
                dragging
                        ? CursorTypes.RESIZE_ALL
                        : hover >= 0 && hover < 6
                                ? CursorTypes.POINTING_HAND
                                : CursorTypes.CROSSHAIR);
        if (!dragging && !selecting) {
            String label = order.name();
            int span = font.width(label) + 10;
            int x = mx + span + 12 < width ? mx + 9 : mx - span - 8;
            int y = my + 25 < height ? my + 8 : my - 20;
            int color = hover >= 0 ? COLORS[hover] : 0xff80ffdd;
            g.fill(x, y, x + span, y + 14, 0xef0b1d24);
            g.fill(x, y, x + 2, y + 14, color);
            g.text(font, label, x + 5, y + 3, color);
        }
        String status;
        if (System.nanoTime() < until) status = notice;
        else if (field.target() >= 0)
            status =
                    NAMES[field.target()]
                            + "   "
                            + field.order(field.target())
                            + (field.count() == 0
                                    ? "   Select I or T"
                                    : "   " + field.count() + " selected");
        else
            status =
                    field.count() == 0
                            ? "Select I or T   Right click a target"
                            : field.count() + " selected   Right click to preview";
        int half = font.width(status) / 2 + 8;
        g.fill(width / 2 - half, height - 23, width / 2 + half, height - 7, 0xde0b1d24);
        g.centeredText(font, status, width / 2, height - 19, 0xffadffdf);
    }
}
