package io.github.zer0x9o.commandcraft.mixin;

import io.github.zer0x9o.commandcraft.CameraRig;
import io.github.zer0x9o.commandcraft.CommanderScreen;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Change only the render camera after vanilla alignment and before frustum setup. */
@Mixin(Camera.class)
abstract class CommanderCameraMixin {
    /** Vanilla recomputes this view flag on the next normal camera update. */
    @Shadow private boolean detached;

    /** Vanilla rotation updates direction vectors and cached matrices together. */
    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    /** Set the pivot before backing away along the view direction. */
    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    /** Move along the camera's own axes. */
    @Shadow
    protected abstract void move(float forward, float up, float left);

    /** Allow normal alignment to resume on the first frame outside the preview. */
    @Inject(method = "alignWithEntity(F)V", at = @At("RETURN"))
    private void commandcraft$preview(float partialTick, CallbackInfo callback) {
        Minecraft game = Minecraft.getInstance();
        if (!(game.gui.screen() instanceof CommanderScreen screen) || game.player == null) return;
        CameraRig rig = screen.frame();
        detached = true;
        setRotation(CameraRig.YAW, CameraRig.PITCH);
        setPosition(game.player.getX() + rig.x(), screen.groundY(), game.player.getZ() + rig.z());
        move((float) -rig.distance(), 0, 0);
    }
}
