package com.michaelsebero.manytweaks.wolves;

import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.util.math.BlockPos;

/** The alpha leads its pack to one far place after another, and waits for members that fall behind. */
final class AIRoam extends EntityAIBase {

    private static final double ARRIVED = 12.0;
    private static final double BEHIND = 16.0;
    private static final int MAX_WAIT = 200;
    private static final int MAX_FAILURES = 4;

    private final EntityWolf wolf;
    private BlockPos destination;
    private int restUntil;
    private int waited;
    private int failures;
    private double lastX;
    private double lastZ;

    AIRoam(EntityWolf wolf) {
        this.wolf = wolf;
        restUntil = 100;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (wolf.ticksExisted < restUntil || !canRoam()) {
            return false;
        }
        if (destination == null) {
            BlockPos home = WolfPack.of(wolf).getHome();
            double angle = wolf.getRNG().nextDouble() * Math.PI * 2.0;
            double distance = Math.sqrt(wolf.getRNG().nextDouble()) * ManyTweaksConfig.wolfPacks.roamRange;
            destination = home.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
            failures = 0;
        }
        return true;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return destination != null && canRoam();
    }

    private boolean canRoam() {
        return WolfPack.isAlpha(wolf) && wolf.getAttackTarget() == null && !wolf.isInWater();
    }

    @Override
    public void startExecuting() {
        waited = 0;
        walk();
    }

    @Override
    public void updateTask() {
        // Tasks are only stopped every few ticks, so this can still run after the destination was given up.
        if (destination == null || !wolf.getNavigator().noPath()) {
            return;
        }
        if (distanceTo(destination.getX(), destination.getZ()) < ARRIVED) {
            rest(200 + wolf.getRNG().nextInt(1000));
        } else if (!isAnyoneBehind() || ++waited > MAX_WAIT) {
            waited = 0;
            failures = distanceTo(lastX, lastZ) < 2.0 ? failures + 1 : 0;
            walk();
        }
    }

    @Override
    public void resetTask() {
        wolf.getNavigator().clearPath();
    }

    private void walk() {
        lastX = wolf.posX;
        lastZ = wolf.posZ;
        if (failures >= MAX_FAILURES || !Trail.walkTowards(wolf, destination.getX(), destination.getZ(), 1.0)) {
            rest(40);
        }
    }

    private void rest(int ticks) {
        destination = null;
        restUntil = wolf.ticksExisted + ticks;
    }

    private boolean isAnyoneBehind() {
        for (EntityWolf member : WolfPack.of(wolf).getMembers()) {
            if (member.isEntityAlive() && member.getDistance(wolf) > BEHIND) {
                return true;
            }
        }
        return false;
    }

    private double distanceTo(double x, double z) {
        return Math.sqrt((x - wolf.posX) * (x - wolf.posX) + (z - wolf.posZ) * (z - wolf.posZ));
    }
}
