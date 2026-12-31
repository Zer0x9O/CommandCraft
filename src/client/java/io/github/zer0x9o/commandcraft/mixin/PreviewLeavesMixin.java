package io.github.zer0x9o.commandcraft.mixin;

import io.github.zer0x9o.commandcraft.LeafWindow;

import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Change the sampled mesh input only, never the client or server level. */
@Mixin(SectionCompiler.class)
abstract class PreviewLeavesMixin {
    /** The single lookup per block in the 26.4.1 terrain compilation loop. */
    @Redirect(
            method = "compile",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/chunk/RenderSectionRegion;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState commandcraft$mask(RenderSectionRegion region, BlockPos pos) {
        return LeafWindow.visible(region, pos, region.getBlockState(pos));
    }
}
