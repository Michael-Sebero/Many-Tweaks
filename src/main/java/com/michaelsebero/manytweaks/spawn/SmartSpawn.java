package com.michaelsebero.manytweaks.spawn;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.stats.StatList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/** Moves the world spawn, and players who appear without a bed, away from water and lava. */
@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
public final class SmartSpawn {

    private static final int FIRST_RING = 16;
    private static final double RING_GROWTH = 1.4;
    private static final int SPOTS_PER_RING = 8;
    private static final int HEIGHT = 3;
    /** Players appear up to 5 blocks from the world spawn, and on a slope also higher or lower. */
    private static final int SPREAD = 5;

    private SmartSpawn() { }

    /** Only once per world. Otherwise a pond built near the spawn later would move it. */
    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load event) {
        if (!ManyTweaksConfig.smartSpawn.enabled || !(event.getWorld() instanceof WorldServer)
                || event.getWorld().provider.getDimension() != 0) {
            return;
        }
        WorldServer world = (WorldServer) event.getWorld();
        if (world.getMapStorage().getOrLoadData(Checked.class, Checked.NAME) != null) {
            return;
        }
        BlockPos spawn = world.getTopSolidOrLiquidBlock(world.getSpawnPoint());
        if (isNearLiquid(world, spawn, 0)) {
            BlockPos dry = findDryLand(world, spawn);
            if (dry == null) {
                ManyTweaks.LOG.warn("Found no dry land within {} blocks of the world spawn", ManyTweaksConfig.smartSpawn.searchRange);
            } else {
                world.setSpawnPoint(dry);
                ManyTweaks.LOG.info("Moved the world spawn from {} to {}, away from water or lava", spawn, dry);
            }
        }
        Checked checked = new Checked(Checked.NAME);
        checked.markDirty();
        world.getMapStorage().setData(Checked.NAME, checked);
    }

    /** Play time counts every tick, so it is 0 only when a player joins for the first time. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP
                && ((EntityPlayerMP) event.player).getStatFile().readStat(StatList.PLAY_ONE_MINUTE) == 0) {
            moveToDryLand(event.player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        moveToDryLand(event.player);
    }

    private static void moveToDryLand(EntityPlayer player) {
        World world = player.world;
        if (!ManyTweaksConfig.smartSpawn.enabled || world.isRemote || !world.provider.isSurfaceWorld()
                || player.getBedLocation(player.dimension) != null) {
            return;
        }
        BlockPos pos = new BlockPos(player);
        BlockPos dry = isNearLiquid(world, pos, 0) ? findDryLand(world, pos) : null;
        if (dry != null) {
            player.setPositionAndUpdate(dry.getX() + 0.5, dry.getY(), dry.getZ() + 0.5);
            player.setSpawnPoint(dry, true);
        }
    }

    /**
     * Looks outwards in rings that get farther apart, so 13 rings reach 1000 blocks.
     * The biome is known without generating the land, so water is skipped quickly.
     */
    private static BlockPos findDryLand(World world, BlockPos center) {
        double turn = 0;
        for (double radius = FIRST_RING; radius <= ManyTweaksConfig.smartSpawn.searchRange; radius *= RING_GROWTH) {
            turn += Math.PI / SPOTS_PER_RING;
            for (int i = 0; i < SPOTS_PER_RING; i++) {
                double angle = turn + 2 * Math.PI * i / SPOTS_PER_RING;
                BlockPos column = center.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
                if (!world.getWorldBorder().contains(column) || isWet(world.getBiomeProvider().getBiome(column))) {
                    continue;
                }
                BlockPos ground = world.getTopSolidOrLiquidBlock(column);
                if (isSafe(world, ground) && !isNearLiquid(world, ground, SPREAD)) {
                    return ground;
                }
            }
        }
        return null;
    }

    private static boolean isWet(Biome biome) {
        return BiomeDictionary.hasType(biome, BiomeDictionary.Type.WATER) || BiomeDictionary.hasType(biome, BiomeDictionary.Type.BEACH)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.SWAMP);
    }

    private static boolean isSafe(World world, BlockPos pos) {
        return pos.getY() > 0 && world.getBlockState(pos.down()).isTopSolid() && isFree(world, pos) && isFree(world, pos.up());
    }

    private static boolean isFree(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return !state.getMaterial().blocksMovement() && !state.getMaterial().isLiquid();
    }

    /** Open water and lava count at any height, so that a hill above a lake is still next to it. Underground they only count close by. */
    private static boolean isNearLiquid(World world, BlockPos center, int margin) {
        int distance = ManyTweaksConfig.smartSpawn.liquidDistance + margin;
        int height = HEIGHT + margin;
        for (BlockPos pos : BlockPos.getAllInBoxMutable(center.add(-distance, -height, -distance), center.add(distance, height, distance))) {
            if (world.getBlockState(pos).getMaterial().isLiquid()) {
                return true;
            }
        }
        for (BlockPos pos : BlockPos.getAllInBoxMutable(center.add(-distance, 0, -distance), center.add(distance, 0, distance))) {
            if (world.getBlockState(world.getPrecipitationHeight(pos).down()).getMaterial().isLiquid()) {
                return true;
            }
        }
        return false;
    }

    /** Its presence in the save means that the world spawn has been checked. */
    public static final class Checked extends WorldSavedData {

        private static final String NAME = "manytweaks_spawn";

        public Checked(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) { }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound tag) {
            return tag;
        }
    }
}
