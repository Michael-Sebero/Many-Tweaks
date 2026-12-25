package com.michaelsebero.manytweaks.projectiles;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
public final class FlamingProjectileHandler {

    private FlamingProjectileHandler() { }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onImpact(ProjectileImpactEvent event) {
        Entity projectile = event.getEntity();
        RayTraceResult hit = event.getRayTraceResult();
        if (ManyTweaksConfig.flamingProjectiles.enabled && !projectile.world.isRemote && projectile.isBurning()
                && hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
            ignite(projectile.world, hit.getBlockPos(), hit.sideHit, getShooter(projectile));
        }
    }

    private static void ignite(World world, BlockPos block, EnumFacing side, Entity shooter) {
        BlockPos pos = block.offset(side);
        if (!canBurn(world, pos, side) || !Blocks.FIRE.canPlaceBlockAt(world, pos)) {
            return;
        }
        if (shooter instanceof EntityLiving && !ForgeEventFactory.getMobGriefingEvent(world, shooter)) {
            return;
        }
        if (!(shooter instanceof EntityPlayer)) {
            world.setBlockState(pos, Blocks.FIRE.getDefaultState());
            return;
        }
        EntityPlayer player = (EntityPlayer) shooter;
        if (world.isBlockModifiable(player, pos) && player.canPlayerEdit(pos, side, ItemStack.EMPTY)) {
            BlockSnapshot before = BlockSnapshot.getBlockSnapshot(world, pos);
            world.setBlockState(pos, Blocks.FIRE.getDefaultState());
            if (ForgeEventFactory.onPlayerBlockPlace(player, before, side, EnumHand.MAIN_HAND).isCanceled()) {
                before.restore(true, false);
            }
        }
    }

    /** Air, or something like tall grass that would burn away anyway. */
    private static boolean canBurn(World world, BlockPos pos, EnumFacing side) {
        IBlockState state = world.getBlockState(pos);
        return world.isAirBlock(pos) || state.getMaterial() != Material.FIRE && state.getMaterial().isReplaceable()
                && state.getBlock().isFlammable(world, pos, side.getOpposite());
    }

    private static Entity getShooter(Entity projectile) {
        if (projectile instanceof EntityArrow) {
            return ((EntityArrow) projectile).shootingEntity;
        }
        if (projectile instanceof EntityFireball) {
            return ((EntityFireball) projectile).shootingEntity;
        }
        return projectile instanceof EntityThrowable ? ((EntityThrowable) projectile).getThrower() : null;
    }
}
