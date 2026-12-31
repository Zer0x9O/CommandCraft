package io.github.zer0x9o.commandcraft;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Private Creative preview. Input and visibility overrides expire with this screen. */
public final class CommanderScreen extends Screen {
    // Restore this exact screen to retain its balance and partially paid order.
    private final TabletScreen parent;
    private PracticeOverlay practice;
    private MovementDrill drill;
    private String hint = "M   Maneuvers     T   Selection practice";

    /** Submit temporary units during the level geometry collection pass. */
    void submitUnits(net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext ctx) {
        if (drill != null) drill.submit(ctx);
    }

    private long hintUntil = System.nanoTime() + 4_000_000_000L;
    private final CameraRig rig = new CameraRig();
    private final CameraKeys keys = new CameraKeys();
    private final GroundHeight ground = new GroundHeight();
    // Use monotonic time because the integrated server is paused in the preview.
    private long lastFrame = System.nanoTime(), nextReadout;
    private boolean dragging, diagnostics, edgeArmed;
    private double mouseX, mouseY, groundY;
    // Precompute tenths to avoid allocating status strings on every camera frame.
    private static final String[] SPEED_LABELS = speedLabels();

    /** Build the fixed 0.0 through 14.0 blocks/s scale once. */
    private static String[] speedLabels() {
        String[] labels = new String[141];
        for (int i = 0; i < labels.length; i++)
            labels[i] = "Pan  " + i / 10 + "." + i % 10 + " blocks/s";
        return labels;
    }

    private final String[] lines = new String[5];

    /** Retain the tablet's existing production exercise. */
    CommanderScreen(TabletScreen parent) {
        super(Component.literal("Commander preview"));
        this.parent = parent;
    }

    /**
     * Advance on render frames while the integrated server remains paused.
     *
     * @return camera state for this render frame
     */
    public CameraRig frame() {
        long now = System.nanoTime();
        double dt = Math.clamp((now - lastFrame) / 1e9, 0, .05);
        lastFrame = now;
        var window = minecraft.getWindow();
        double x = minecraft.mouseHandler.getScaledXPos(window);
        double y = minecraft.mouseHandler.getScaledYPos(window);
        // Key releases may go to another application after a focus change.
        if (!minecraft.isWindowActive()) {
            if (practice != null) practice.cancel();
            if (drill != null) drill.cancel();
            keys.clear();
            dragging = edgeArmed = false;
            rig.advance(0, 0, dt);
        } else if (practice != null && practice.selecting()) {
            rig.advance(0, 0, dt);
        } else if (dragging) {
            rig.drag(x - mouseX, y - mouseY, height);
            mouseX = x;
            mouseY = y;
            rig.advance(0, 0, dt);
        } else {
            // Return to the interior before scrolling after focus changes or Home.
            boolean inside = x >= 0 && x < width && y >= 0 && y < height;
            int right = inside ? CameraRig.edge(x, width) : 0;
            int forward = inside ? -CameraRig.edge(y, height) : 0;
            if (drill != null && drill.captured(y)) right = forward = 0;
            if (inside && right == 0 && forward == 0) edgeArmed = true;
            keys.advance(rig, dt, edgeArmed ? right : 0, edgeArmed ? forward : 0);
        }
        if (minecraft.level != null && minecraft.player != null) {
            double px = minecraft.player.getX() + rig.x(), pz = minecraft.player.getZ() + rig.z();
            ground.update(minecraft.level, px, pz, minecraft.player.getY(), now, dt);
            // Smooth terrain tracking runs first. Collision clearance can override it immediately.
            groundY = ground.protect(minecraft.level, px, pz, rig.distance(), dt);
            // Compute the visual mask from the corrected pivot, not the player position.
            LeafWindow.follow(minecraft.level, px, groundY, pz, rig.distance());
        }
        if (drill != null && minecraft.isWindowActive()) drill.update(dt);
        return rig;
    }

    /**
     * @return smoothed elevation in world coordinates of the viewing pivot
     */
    public double groundY() {
        return groundY;
    }

    /** Ignore OS repeats for toggles, leaving Escape to vanilla Screen. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == InputConstants.KEY_HOME) {
            if (drill != null) drill.cancel();
            if (practice != null) practice.cancel();
            keys.clear();
            edgeArmed = dragging = false;
        }
        if (keys.handle(key, true, rig)) return true;
        // SDL's physical number row is ordered 1 through 9, then 0.
        // Only intercept number keys while a practice field owns the group slots.
        if (drill != null && drill.modifier(key, true)) return true;
        if ((practice != null || drill != null)
                && key >= InputConstants.KEY_1
                && key <= InputConstants.KEY_0) {
            int digit = (key - InputConstants.KEY_1 + 1) % 10;
            if (!event.repeat()) {
                if (drill != null) drill.group(digit, event.hasControlDown(), event.hasShiftDown());
                else practice.group(digit, event.hasControlDown(), event.hasShiftDown());
            }
            return true;
        }
        switch (key) {
            case InputConstants.KEY_M -> {
                if (!event.repeat()) {
                    if (drill != null) drill = null;
                    else {
                        practice = null;
                        rig.reset();
                        keys.clear();
                        edgeArmed = dragging = false;
                        try {
                            drill = new MovementDrill(minecraft);
                        } catch (IllegalArgumentException unavailable) {
                            hint = unavailable.getMessage();
                            hintUntil = System.nanoTime() + 4_000_000_000L;
                        }
                    }
                    nextReadout = Long.MIN_VALUE;
                }
            }
            case InputConstants.KEY_F, InputConstants.KEY_H -> {
                if (drill == null) return super.keyPressed(event);
                if (!event.repeat()) {
                    if (key == InputConstants.KEY_F) drill.formation();
                    else drill.halt();
                }
            }
            case InputConstants.KEY_T -> {
                drill = null;
                if (!event.repeat()) {
                    if (practice == null) {
                        rig.reset();
                        keys.clear();
                        edgeArmed = dragging = false;
                        practice = new PracticeOverlay();
                    } else practice = null;
                    nextReadout = Long.MIN_VALUE;
                }
            }
            case InputConstants.KEY_F8 -> {
                if (!event.repeat()) {
                    diagnostics = !diagnostics;
                    nextReadout = Long.MIN_VALUE;
                }
            }
            default -> {
                return super.keyPressed(event);
            }
        }
        return true;
    }

    /** Stop movement immediately on release. */
    @Override
    public boolean keyReleased(KeyEvent event) {
        if (drill != null && drill.modifier(event.key(), false)) return true;
        return keys.handle(event.key(), false, rig) || super.keyReleased(event);
    }

    /** Anchor a drag with the middle mouse button at the current scaled pointer position. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (drill != null && !dragging && (event.isLeftMouse() || event.isRightMouse())) {
            drill.press(event, twice);
            return true;
        }
        if (practice != null && !dragging && (event.isLeftMouse() || event.isRightMouse())) {
            practice.press(event, twice);
            return true;
        }
        if (practice != null) practice.cancel();
        if (!event.isMiddleMouse()) return super.mouseClicked(event, twice);
        dragging = true;
        edgeArmed = false;
        mouseX = event.x();
        mouseY = event.y();
        return true;
    }

    /** Include any motion between the last frame and the release event. */
    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (drill != null && event.isLeftMouse()) {
            drill.release(event);
            return true;
        }
        if (practice != null && event.isLeftMouse()) {
            practice.release(event);
            return true;
        }
        if (!event.isMiddleMouse()) return super.mouseReleased(event);
        if (dragging) rig.drag(event.x() - mouseX, event.y() - mouseY, height);
        dragging = false;
        return true;
    }

    /** Consume wheel input without switching inventory slots. */
    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        rig.scroll(vertical);
        return true;
    }

    /** Pause private single player gameplay. */
    @Override
    public boolean isPauseScreen() {
        return true;
    }

    /** Keep the terrain visible without menu blur. */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {}

    /** Cache text four times per second. Use the actual render camera for XYZ. */
    private void refresh(long now) {
        var pos = minecraft.gameRenderer.mainCamera().position();
        var runtime = Runtime.getRuntime();
        long used = (runtime.totalMemory() - runtime.freeMemory()) >> 20;
        lines[0] =
                minecraft.getFps()
                        + " FPS   Heap "
                        + used
                        + " / "
                        + (runtime.maxMemory() >> 20)
                        + " MiB";
        lines[1] =
                "Camera XYZ   "
                        + Math.round(pos.x)
                        + "   "
                        + Math.round(pos.y)
                        + "   "
                        + Math.round(pos.z);
        lines[2] =
                "Distance "
                        + Math.round(rig.distance())
                        + "   Yaw "
                        + CameraRig.YAW
                        + "   Pitch 50";
        lines[3] =
                "Chunks "
                        + minecraft.level.getChunkSource().getLoadedChunksCount()
                        + "   Pan mode   Instant";
        lines[4] =
                practice == null
                        ? "RTS units 0   Simulation inactive"
                        : "6 practice units   Orders preview only";
        nextReadout = now + 250_000_000L;
    }

    /** Default to a clear view. F8 enables the development readout. */
    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        long now = System.nanoTime();
        if (diagnostics && minecraft.level != null) {
            if (lines[0] == null || now >= nextReadout) refresh(now);
            // The old tall panel obscured the target row at 16 blocks.
            if (practice != null || drill != null) {
                g.fill(5, 5, 249, 30, 0xdd102324);
                g.text(font, lines[0], 10, 8, 0xffc4ffec);
                g.text(font, lines[2], 10, 19, 0xffc4ffec);
            } else {
                g.fill(5, 5, 249, 92, 0xdd102324);
                for (int i = 0; i < lines.length; i++)
                    g.text(font, lines[i], 10, 10 + i * 11, 0xffc4ffec);
                int tenths = Math.clamp(Math.round(rig.panSpeed() * 10), 0, 140);
                g.text(font, SPEED_LABELS[tenths], 10, 66, 0xffe1fff4);
                g.fill(10, 80, 241, 85, 0xff355251);
                if (tenths > 0) g.fill(10, 80, 10 + 231 * tenths / 140, 85, 0xff5ceac2);
            }
        }
        if (drill != null) {
            var win = minecraft.getWindow();
            drill.draw(
                    g,
                    font,
                    minecraft,
                    width,
                    height,
                    (int) minecraft.mouseHandler.getScaledXPos(win),
                    (int) minecraft.mouseHandler.getScaledYPos(win));
        } else if (practice != null) {
            var window = minecraft.getWindow();
            practice.draw(
                    g,
                    font,
                    rig,
                    groundY,
                    minecraft.gameRenderer.mainCamera().getFov(),
                    width,
                    height,
                    (int) minecraft.mouseHandler.getScaledXPos(window),
                    (int) minecraft.mouseHandler.getScaledYPos(window),
                    dragging);
        } else if (now < hintUntil) {
            g.centeredText(font, hint, width / 2, height - 23, 0xffa3ffda);
        }
    }

    /** Restore terrain even when Minecraft replaces the screen without Escape. */
    @Override
    public void removed() {
        LeafWindow.clear(minecraft.level);
        super.removed();
    }

    /** Returning to the tablet removes every render override used by the preview. */
    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
