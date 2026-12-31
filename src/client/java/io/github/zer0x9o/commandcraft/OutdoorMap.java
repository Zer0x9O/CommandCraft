package io.github.zer0x9o.commandcraft;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Arrays;

/** Cache a bounded, outdoor height field without editing blocks for the paused drill. */
final class OutdoorMap implements Maneuvers.Terrain {
    private static final int EDGE = 164, SIZE = 2 * EDGE + 1, UNKNOWN = Integer.MAX_VALUE;
    private final int[] cache = new int[SIZE * SIZE];
    private final ClientLevel level;
    private final int originX, originZ;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    /** Create a fresh cache on entering the exercise. */
    OutdoorMap(ClientLevel level, int x, int z) {
        this.level = level;
        originX = x;
        originZ = z;
        Arrays.fill(cache, UNKNOWN);
    }

    /** Find dry supported surfaces. Ignore leaves but keep trunks and water impassable. */
    @Override
    public int height(int x, int z) {
        int col = x - originX + EDGE, row = z - originZ + EDGE;
        if (col < 0 || row < 0 || col >= SIZE || row >= SIZE) return Maneuvers.WALL;
        int key = col + row * SIZE;
        if (cache[key] != UNKNOWN) return cache[key];
        if (!level.hasChunk(x >> 4, z >> 4)) return Maneuvers.WALL;
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        for (int y = top; y >= level.getMinY() && y > top - 48; y--) {
            var state = level.getBlockState(pos.set(x, y, z));
            if (!state.getFluidState().isEmpty() || state.is(BlockTags.LOGS)) break;
            if (state.isAir()
                    || state.is(BlockTags.LEAVES)
                    || state.getCollisionShape(level, pos).isEmpty()) continue;
            if (state.isFaceSturdy(level, pos, Direction.UP)) return cache[key] = y + 1;
            break;
        }
        return cache[key] = Maneuvers.WALL;
    }
}
