package com.michaelsebero.manytweaks.zombies;

import java.util.ArrayList;
import java.util.List;

import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockGlass;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockStainedGlass;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;

/** Breaks the glass between a zombie and a player it could see if the glass were not there. */
final class AIBreakGlass extends EntityAIBase {

    private static final double GLASS_RANGE_SQ = 4.0 * 4.0;
    private static final double REACH_SQ = 2.0 * 2.0;

    private final EntityZombie zombie;
    /** The glass being broken: the block in the line of sight, then what blocks the zombie's body below or above it. */
    private final List<BlockPos> opening = new ArrayList<>();
    private EntityPlayer player;
    private BlockPos glass;
    private int breakingTicks;
    private int shownProgress;

    AIBreakGlass(EntityZombie zombie) {
        this.zombie = zombie;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (!isAllowed()) {
            return false;
        }
        double range = ManyTweaksConfig.zombies.range;
        player = zombie.world.getNearestAttackablePlayer(zombie, range, range);
        glass = player == null ? null : findGlass();
        return glass != null && zombie.getDistanceSqToCenter(glass) <= GLASS_RANGE_SQ;
    }

    @Override
    public boolean shouldContinueExecuting() {
        double range = ManyTweaksConfig.zombies.range;
        return isAllowed() && player.isEntityAlive() && !player.capabilities.disableDamage
                && zombie.getDistanceSq(player) <= range * range
                && isGlass(zombie.world.getBlockState(glass)) && findGlass() != null;
    }

    @Override
    public void startExecuting() {
        breakingTicks = 0;
        shownProgress = -1;
    }

    @Override
    public void resetTask() {
        showProgress(-1);
        opening.clear();
        player = null;
        glass = null;
    }

    @Override
    public void updateTask() {
        if (zombie.getDistanceSqToCenter(glass) > REACH_SQ) {
            if (zombie.getNavigator().noPath()) {
                zombie.getNavigator().tryMoveToXYZ(glass.getX() + 0.5, glass.getY(), glass.getZ() + 0.5, 1.0);
            }
            return;
        }
        zombie.getNavigator().clearPath();
        zombie.getLookHelper().setLookPosition(glass.getX() + 0.5, glass.getY() + 0.5, glass.getZ() + 0.5, 30.0F, 30.0F);

        if (breakingTicks == 0) {
            int feet = (int) Math.floor(zombie.posY + 0.5);
            addToOpening(glass);
            addToOpening(new BlockPos(glass.getX(), feet, glass.getZ()));
            addToOpening(new BlockPos(glass.getX(), feet + 1, glass.getZ()));
        }
        if (breakingTicks % 20 == 0) {
            zombie.world.playSound(null, glass, SoundEvents.BLOCK_GLASS_HIT, SoundCategory.BLOCKS, 1.0F, 1.0F);
        }
        breakingTicks++;
        if (breakingTicks < ManyTweaksConfig.zombies.breakTicks) {
            int progress = breakingTicks * 10 / ManyTweaksConfig.zombies.breakTicks;
            if (progress != shownProgress) {
                shownProgress = progress;
                showProgress(progress);
            }
        } else {
            opening.forEach(this::breakGlass);
            zombie.setAttackTarget(player);
            zombie.getNavigator().tryMoveToEntityLiving(player, 1.0);
        }
    }

    private void addToOpening(BlockPos pos) {
        if (!opening.contains(pos) && isGlass(zombie.world.getBlockState(pos))) {
            opening.add(pos);
        }
    }

    /** Clients show one cracked block per breaker ID, so the extra blocks use negative IDs, which no entity has. */
    private void showProgress(int progress) {
        for (int i = 0; i < opening.size(); i++) {
            int breaker = i == 0 ? zombie.getEntityId() : -2 * zombie.getEntityId() - i;
            zombie.world.sendBlockBreakProgress(breaker, opening.get(i), progress);
        }
    }

    private boolean isAllowed() {
        return ManyTweaksConfig.zombies.enabled
                && !(zombie instanceof EntityPigZombie && !((EntityPigZombie) zombie).isAngry())
                && ForgeEventFactory.getMobGriefingEvent(zombie.world, zombie);
    }

    private void breakGlass(BlockPos pos) {
        World world = zombie.world;
        IBlockState state = world.getBlockState(pos);
        if (isGlass(state) && state.getBlock().canEntityDestroy(state, world, pos, zombie)
                && ForgeEventFactory.onEntityDestroyBlock(zombie, pos, state)) {
            world.destroyBlock(pos, true);
        }
    }

    /** The first glass on the line to the player, or null if there is none or something solid is in the way. */
    private BlockPos findGlass() {
        World world = zombie.world;
        Vec3d from = zombie.getPositionEyes(1.0F);
        Vec3d to = player.getPositionEyes(1.0F);
        Vec3d direction = to.subtract(from).normalize();
        double distance = from.distanceTo(to);
        BlockPos first = null;
        BlockPos last = null;
        for (double d = 0.0; d < distance; d += 0.25) {
            BlockPos pos = new BlockPos(from.add(direction.scale(d)));
            if (pos.equals(last)) {
                continue;
            }
            last = pos;
            IBlockState state = world.getBlockState(pos);
            if (state.getCollisionBoundingBox(world, pos) == Block.NULL_AABB
                    || state.collisionRayTrace(world, pos, from, to) == null) {
                continue;
            }
            if (!isGlass(state)) {
                return null;
            }
            if (first == null) {
                first = pos;
            }
        }
        return first;
    }

    /** Iron bars are a BlockPane too, but not of glass. */
    private static boolean isGlass(IBlockState state) {
        Block block = state.getBlock();
        return state.getMaterial() == Material.GLASS
                && (block instanceof BlockGlass || block instanceof BlockStainedGlass || block instanceof BlockPane);
    }
}
