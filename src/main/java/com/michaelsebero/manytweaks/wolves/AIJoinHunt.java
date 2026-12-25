package com.michaelsebero.manytweaks.wolves;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;

/** Attacks what another member of the pack has found. */
final class AIJoinHunt extends EntityAIBase {

    private static final double MAX_DISTANCE = 32.0;

    private final EntityWolf wolf;
    private EntityLivingBase prey;

    AIJoinHunt(EntityWolf wolf) {
        this.wolf = wolf;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        prey = wolf.getAttackTarget() == null ? findPrey(null) : null;
        return prey != null;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return wolf.getAttackTarget() == prey && findPrey(prey) != null;
    }

    @Override
    public void startExecuting() {
        WolfPack.of(wolf).joinedHunt = true;
        LongPaths.allow(wolf, MAX_DISTANCE);
        wolf.setAttackTarget(prey);
    }

    @Override
    public void resetTask() {
        WolfPack.of(wolf).joinedHunt = false;
        LongPaths.reset(wolf);
        wolf.setAttackTarget(null);
        prey = null;
    }

    /** Only looks at members that found their prey themselves, or two wolves would keep each other hunting. */
    private EntityLivingBase findPrey(EntityLivingBase wanted) {
        EntityWolf alpha = WolfPack.getAlpha(wolf);
        if (alpha == null) {
            return null;
        }
        EntityLivingBase found = huntedBy(alpha, wanted);
        for (EntityWolf member : WolfPack.of(alpha).getMembers()) {
            if (found != null) {
                break;
            }
            found = huntedBy(member, wanted);
        }
        return found;
    }

    private EntityLivingBase huntedBy(EntityWolf member, EntityLivingBase wanted) {
        EntityLivingBase target = member.getAttackTarget();
        return member != wolf && member.isEntityAlive() && !WolfPack.of(member).joinedHunt && target != null
                && (wanted == null || wanted == target) && isPrey(target) ? target : null;
    }

    private boolean isPrey(EntityLivingBase target) {
        if (target == wolf || !target.isEntityAlive() || wolf.getDistance(target) > MAX_DISTANCE) {
            return false;
        }
        if (target instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) target;
            return !player.isSpectator() && !player.capabilities.disableDamage && !WolfHandler.isCalmedBy(player);
        }
        return true;
    }
}
