package io.github.zer0x9o.commandcraft;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Arrays;

/** Estimate outdoor ground from nearby loaded columns with no server requests. */
final class GroundHeight {
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    // Reuse one buffer and sort only valid samples. Unloaded columns never contribute a zero.
    private final int[] heights = new int[5];
    private int lastX, lastZ;
    private double current, target;
    private boolean initialized;
    private long nextSample;

    /** Use the median to reject isolated rooftops, tree trunks and narrow gullies. */
    private double sample(ClientLevel level, int x, int z, double fallback) {
        int count = 0;
        for (int i = 0; i < 5; i++) {
            int bx = x + (i == 1 ? 3 : i == 2 ? -3 : 0);
            int bz = z + (i == 3 ? 3 : i == 4 ? -3 : 0);
            if (!level.hasChunk(bx >> 4, bz >> 4)) continue;
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz) - 1;
            // Ignore foliage, logs and construction materials above a natural floor.
            for (int y = top; y >= level.getMinY() && y > top - 48; y--) {
                var b = level.getBlockState(cursor.set(bx, y, bz));
                if (b.is(BlockTags.DIRT)
                        || b.is(BlockTags.BASE_STONE_OVERWORLD)
                        || b.is(BlockTags.SAND)
                        || b.is(BlockTags.SNOW)
                        || b.is(BlockTags.ICE)
                        || b.is(BlockTags.BADLANDS_TERRACOTTA)
                        || b.is(Blocks.GRAVEL)
                        || b.is(Blocks.WATER)
                        || b.is(Blocks.CLAY)
                        || b.is(Blocks.BEDROCK)
                        || b.is(Blocks.DIRT_PATH)
                        || b.is(Blocks.MUD)) {
                    heights[count++] = y + 1;
                    break;
                }
            }
        }
        if (count == 0) return fallback;
        // The median avoids a single high outlier lifting the entire view.
        Arrays.sort(heights, 0, count);
        return heights[count / 2];
    }

    /** Resample at most 10 times per second as terrain changes, easing between heights. */
    double update(ClientLevel level, double x, double z, double fallback, long now, double dt) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        if (!initialized || (now >= nextSample && (lastX != bx || lastZ != bz))) {
            target = sample(level, bx, bz, initialized ? target : fallback);
            if (!initialized) current = target;
            initialized = true;
            lastX = bx;
            lastZ = bz;
            nextSample = now + 100_000_000L;
        }
        current += (target - current) * (1 - Math.exp(-7 * dt));
        return current;
    }

    /** Inspect loaded columns under the near camera volume, including during zoom. */
    double protect(ClientLevel level, double x, double z, double distance, double dt) {
        double side = distance * VisibilityMath.SIDE;
        double rise = distance * VisibilityMath.SIN;
        double eyeX = x + side, eyeZ = z - side;
        double floor = level.getMinY();
        // Include adjacent columns when the near plane crosses a block boundary.
        for (int bx = (int) Math.floor(eyeX - .4); bx <= Math.floor(eyeX + .4); bx++) {
            for (int bz = (int) Math.floor(eyeZ - .4); bz <= Math.floor(eyeZ + .4); bz++) {
                if (!level.hasChunk(bx >> 4, bz >> 4)) continue;
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz);
                if (top + 1.25 <= current + rise) continue;
                for (int y = top - 1; y >= level.getMinY(); y--) {
                    var state = level.getBlockState(cursor.set(bx, y, bz));
                    if (state.isAir() || state.is(BlockTags.LEAVES)) continue;
                    if (!state.getFluidState().isEmpty()
                            || !state.getCollisionShape(level, cursor).isEmpty()) {
                        floor = Math.max(floor, y + 2.25);
                        break;
                    }
                }
            }
        }
        // Lift immediately, then relax the extra clearance without lagging behind zoom.
        lift = VisibilityMath.safeY(0, lift, floor - current - rise, dt);
        return current + lift;
    }

    /** Extra clearance above the smoothed pivot, in blocks. */
    private double lift;
}
