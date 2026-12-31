package io.github.zer0x9o.commandcraft.mixin;

import io.github.zer0x9o.commandcraft.CommanderScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skip vanilla HUD drawing exclusively while the preview owns the screen. */
@Mixin(Hud.class)
abstract class PreviewHudMixin {
    /** Leave the user's F1 state and menu rendering untouched. */
    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void commandcraft$hideHud(GuiGraphicsExtractor graphics, CallbackInfo callback) {
        if (Minecraft.getInstance().gui.screen() instanceof CommanderScreen) callback.cancel();
    }
}
