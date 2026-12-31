package io.github.zer0x9o.commandcraft.mixin;

import io.github.zer0x9o.commandcraft.CommanderScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Filter the local player from the preview without modifying world or player state. */
@Mixin(LevelExtractor.class)
abstract class PreviewPlayerMixin {
    /** Preserve visibility checks for every other entity. */
    @Inject(method = "isEntityVisible", at = @At("HEAD"), cancellable = true)
    private void commandcraft$hidePlayer(
            Entity entity,
            Frustum frustum,
            double x,
            double y,
            double z,
            float partial,
            long time,
            CallbackInfoReturnable<Boolean> callback) {
        Minecraft game = Minecraft.getInstance();
        if (entity == game.player && game.gui.screen() instanceof CommanderScreen)
            callback.setReturnValue(false);
    }
}
