package com.michaelsebero.manytweaks.wolves;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.passive.EntityWolf;

final class AIFollowAlpha extends EntityAIBase {

    private static final double START_DISTANCE = 8.0;
    private static final double STOP_DISTANCE = 4.0;
    private static final double DIRECT_DISTANCE = 12.0;
    private static final double SPEED = 1.2;

    private final EntityWolf wolf;
    private EntityWolf alpha;
    private int repathIn;

    AIFollowAlpha(EntityWolf wolf) {
        this.wolf = wolf;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        alpha = wolf.getAttackTarget() == null ? WolfPack.getAlpha(wolf) : null;
        return alpha != null && alpha != wolf && wolf.getDistance(alpha) > START_DISTANCE;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return wolf.getAttackTarget() == null && WolfPack.getAlpha(wolf) == alpha && wolf.getDistance(alpha) > STOP_DISTANCE;
    }

    @Override
    public void startExecuting() {
        repathIn = 0;
    }

    @Override
    public void updateTask() {
        if (--repathIn <= 0) {
            repathIn = 10;
            if (wolf.getDistance(alpha) > DIRECT_DISTANCE || !wolf.getNavigator().tryMoveToEntityLiving(alpha, SPEED)) {
                Trail.walkTowards(wolf, alpha.posX, alpha.posZ, SPEED);
            }
        }
    }

    @Override
    public void resetTask() {
        wolf.getNavigator().clearPath();
        alpha = null;
    }
}
