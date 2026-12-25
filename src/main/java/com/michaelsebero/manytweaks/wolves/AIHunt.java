package com.michaelsebero.manytweaks.wolves;

import java.util.function.BooleanSupplier;

import com.google.common.base.Predicate;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.passive.EntityWolf;

class AIHunt<T extends EntityLivingBase> extends EntityAINearestAttackableTarget<T> {

    private final EntityWolf wolf;
    private final BooleanSupplier enabled;

    AIHunt(EntityWolf wolf, Class<T> prey, BooleanSupplier enabled, Predicate<? super T> filter) {
        super(wolf, prey, 10, false, false, filter);
        this.wolf = wolf;
        this.enabled = enabled;
    }

    @Override
    public boolean shouldExecute() {
        return isHunting() && super.shouldExecute();
    }

    @Override
    public boolean shouldContinueExecuting() {
        // The target is cleared when a player shows the wolf food.
        return isHunting() && wolf.getAttackTarget() != null && super.shouldContinueExecuting()
                && wolf.getAttackTarget() != null;
    }

    @Override
    public void startExecuting() {
        super.startExecuting();
        LongPaths.allow(wolf, getMaxDistance());
    }

    @Override
    public void resetTask() {
        super.resetTask();
        LongPaths.reset(wolf);
    }

    double getMaxDistance() {
        return ManyTweaksConfig.wolves.range;
    }

    @Override
    protected double getTargetDistance() {
        return ManyTweaksConfig.wolves.range;
    }

    final boolean isHunting() {
        return ManyTweaksConfig.wolves.enabled && enabled.getAsBoolean() && !wolf.isTamed();
    }
}
