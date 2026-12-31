package io.github.zer0x9o.commandcraft;

import com.mojang.blaze3d.platform.InputConstants;

/** One set of held keys per preview. KeyEvent.key() supplies physical scan codes. */
final class CameraKeys {
    private boolean forward, left, back, right;

    /** Start with all movement directions released. */
    CameraKeys() {}

    /**
     * Track a press or release. Key repeats are idempotent.
     *
     * @param physicalKey Minecraft physical key ID, independent of typed characters
     * @param pressed true for presses and repeats
     * @param rig current camera to recenter on Home
     * @return whether this event belongs to the camera
     */
    boolean handle(int physicalKey, boolean pressed, CameraRig rig) {
        switch (physicalKey) {
            case InputConstants.KEY_W -> forward = pressed;
            case InputConstants.KEY_A -> left = pressed;
            case InputConstants.KEY_S -> back = pressed;
            case InputConstants.KEY_D -> right = pressed;
            case InputConstants.KEY_HOME -> {
                if (pressed) rig.reset();
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Opposite keys cancel. CameraRig normalizes diagonal movement once per frame. */
    void advance(CameraRig rig, double seconds) {
        advance(rig, seconds, 0, 0);
    }

    /** Keyboard input takes priority over the pointer while any direction is held. */
    void advance(CameraRig rig, double seconds, int edgeX, int edgeY) {
        if (forward || back || left || right)
            rig.advance(
                    (right ? 1 : 0) - (left ? 1 : 0), (forward ? 1 : 0) - (back ? 1 : 0), seconds);
        else rig.advance(edgeX, edgeY, seconds);
    }

    /** Avoid stuck movement after tabbing out. */
    void clear() {
        forward = left = back = right = false;
    }
}
