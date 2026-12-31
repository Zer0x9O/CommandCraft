package io.github.zer0x9o.commandcraft.mixin;

import io.github.zer0x9o.commandcraft.CommanderScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skip toast drawing exclusively while the preview owns the screen. */
@Mixin(ToastManager.class)
abstract class PreviewToastMixin {
    /** Keep the normal notification queue intact. */
    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void commandcraft$hideToasts(GuiGraphicsExtractor graphics, CallbackInfo callback) {
        if (Minecraft.getInstance().gui.screen() instanceof CommanderScreen) callback.cancel();
    }
}
