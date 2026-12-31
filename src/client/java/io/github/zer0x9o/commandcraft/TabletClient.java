package io.github.zer0x9o.commandcraft;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;

/** Routes air clicks to the tablet without changing other items. */
public final class TabletClient implements ClientModInitializer {
    /** Constructed by Fabric only in a game client. */
    public TabletClient() {}

    /** Keep the preview local even when an integrated server shares this JVM. */
    @Override
    public void onInitializeClient() {
        // Submit opaque voxel geometry only during the optional movement drill.
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS
                .register(
                        ctx -> {
                            if (Minecraft.getInstance().gui.screen()
                                    instanceof CommanderScreen screen) screen.submitUnits(ctx);
                        });
        UseItemCallback.EVENT.register(
                (player, level, hand) -> {
                    // Delegate unrelated item use to Minecraft and avoid opening a GUI on the
                    // logical server.
                    if (!level.isClientSide()
                            || player.getItemInHand(hand).getItem() != CommandCraft.TABLET)
                        return InteractionResult.PASS;
                    Minecraft.getInstance().gui.setScreen(new TabletScreen());
                    return InteractionResult.SUCCESS;
                });
    }
}
