package com.michaelsebero.manytweaks.wolves;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.ChunkProviderServer;

/** Covers long distances in short stretches, because a path can only be a few blocks long. */
final class Trail {

    private static final double STRETCH = 11.0;
    private static final int HEIGHT = 7;
    /** Looking for a path reads chunks around the wolf, which generates them if they are new. This is far enough to avoid that. */
    static final int FAR = 4;
    private static final double[] TURNS = {0.0, 0.4, -0.4, 0.8, -0.8, 1.3, -1.3};

    private Trail() { }

    /** @return false if the way is blocked by water, a cliff or land that has not been explored yet */
    static boolean walkTowards(EntityWolf wolf, double x, double z, double speed) {
        double direction = Math.atan2(z - wolf.posZ, x - wolf.posX);
        double length = Math.min(STRETCH, Math.sqrt((x - wolf.posX) * (x - wolf.posX) + (z - wolf.posZ) * (z - wolf.posZ)));
        // Wolves often spawn at the edge of the explored world, and may walk away from it.
        int unexplored = distanceToUnexplored(wolf.world, new BlockPos(wolf));
        for (double turn : TURNS) {
            BlockPos ground = findGround(wolf, wolf.posX + Math.cos(direction + turn) * length,
                    wolf.posZ + Math.sin(direction + turn) * length);
            if (ground != null && distanceToUnexplored(wolf.world, ground) >= unexplored
                    && wolf.getNavigator().tryMoveToXYZ(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, speed)) {
                return true;
            }
        }
        return false;
    }

    private static BlockPos findGround(EntityWolf wolf, double x, double z) {
        BlockPos level = new BlockPos(x, MathHelper.floor(wolf.posY + 0.5), z);
        if (!wolf.world.isBlockLoaded(level)) {
            return null;
        }
        for (int i = 0; i <= HEIGHT * 2; i++) {
            BlockPos pos = level.up(i % 2 == 0 ? -i / 2 : (i + 1) / 2);
            IBlockState below = wolf.world.getBlockState(pos.down());
            if (below.isTopSolid() && isFree(wolf.world, pos)) {
                return pos;
            }
        }
        return null;
    }

    private static boolean isFree(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return !state.getMaterial().blocksMovement() && !state.getMaterial().isLiquid();
    }

    /** @return how many chunks away the nearest chunk is that has not been generated yet, counting no further than 4 */
    static int distanceToUnexplored(World world, BlockPos pos) {
        ChunkProviderServer provider = ((WorldServer) world).getChunkProvider();
        for (int distance = 0; distance < FAR; distance++) {
            for (int x = -distance; x <= distance; x++) {
                for (int z = -distance; z <= distance; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) == distance
                            && !provider.isChunkGeneratedAt((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z)) {
                        return distance;
                    }
                }
            }
        }
        return FAR;
    }
}
