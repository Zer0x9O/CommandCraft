package io.github.zer0x9o.commandcraft;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Immutable snapshots let chunk workers read a camera mask without touching the client. */
public record LeafWindow(int x, int y, int z, int length) {
    /** Workers read one immutable snapshot. Null disables masking outside preview mode. */
    private static volatile LeafWindow active;

    /** Quantize movement to reduce section rebuild frequency. Only call on the client thread. */
    static void follow(ClientLevel level, double x, double y, double z, double distance) {
        // Move the mask in steps of six blocks and change its length in steps of four blocks.
        int bx = (int) Math.round(x / 6) * 6,
                by = (int) Math.round(y / 6) * 6,
                bz = (int) Math.round(z / 6) * 6;
        int length = (int) Math.round(distance / 4) * 4;
        LeafWindow old = active;
        if (old != null && old.x == bx && old.y == by && old.z == bz && old.length == length)
            return;
        LeafWindow next = new LeafWindow(bx, by, bz, length);
        active = next;
        // Restore meshes that fell outside the new corridor before requesting new ones.
        if (old != null) old.refresh(level);
        next.refresh(level);
    }

    /** Rebuild affected sections after exit, including an unexpected screen replacement. */
    static void clear(ClientLevel level) {
        LeafWindow old = active;
        active = null;
        if (level != null && old != null) old.refresh(level);
    }

    /** Limit invalidation to the small bounding volume of the current sight line. */
    private void refresh(ClientLevel level) {
        int span = (int) Math.ceil(length * VisibilityMath.SIDE);
        int rise = (int) Math.ceil(length * VisibilityMath.SIN);
        int margin = (int) Math.ceil(8 + length * .10);
        // Recompile only loaded sections whose palette can actually contain leaves or logs.
        for (int sx = (x - margin) >> 4; sx <= ((x + span + margin) >> 4); sx++) {
            for (int sz = (z - span - margin) >> 4; sz <= ((z + margin) >> 4); sz++) {
                var chunk = level.getChunkSource().getChunkNow(sx, sz);
                if (chunk == null) continue;
                int bottom = Math.max(level.getMinSectionY(), (y - margin) >> 4);
                int top = Math.min(level.getMaxSectionY(), (y + rise + margin) >> 4);
                for (int sy = bottom; sy <= top; sy++) {
                    var section = chunk.getSection(level.getSectionIndexFromSectionY(sy));
                    if (!section.hasOnlyAir()
                            && section.maybeHas(
                                    state ->
                                            state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)))
                        level.setSectionRangeDirty(sx, sy, sz, sx, sy, sz);
                }
            }
        }
    }

    /**
     * Reduce vertical trunk stacks to a low marker at the first log on soil. Read
     * neighboring blocks from the immutable section snapshot only.
     */
    public static BlockState visible(
            net.minecraft.client.renderer.chunk.RenderSectionRegion region,
            BlockPos pos,
            BlockState state) {
        LeafWindow mask = active;
        if (mask == null || !(state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS))) return state;
        if (!VisibilityMath.inside(
                pos.getX() + .5 - mask.x,
                pos.getY() + .5 - mask.y,
                pos.getZ() + .5 - mask.z,
                mask.length)) return state;
        if (state.is(BlockTags.LOGS)) {
            var axis = net.minecraft.world.level.block.RotatedPillarBlock.AXIS;
            if (!state.hasProperty(axis)
                    || state.getValue(axis) != net.minecraft.core.Direction.Axis.Y) return state;
            var below = region.getBlockState(pos.below());
            if (!below.is(BlockTags.LOGS)) {
                if (!below.is(BlockTags.DIRT)
                        || !region.getBlockState(pos.above()).is(BlockTags.LOGS)) return state;
                return Blocks.OAK_SLAB.defaultBlockState();
            }
        }
        return Blocks.AIR.defaultBlockState();
    }
}
