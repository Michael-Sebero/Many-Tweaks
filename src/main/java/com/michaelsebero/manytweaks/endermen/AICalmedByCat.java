package com.michaelsebero.manytweaks.endermen;

import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.Vec3d;

/** Runs instead of the task that makes an enderman angry at whoever looks at it, and stops that one if it is running. */
final class AICalmedByCat extends EntityAIBase {

    private static final double MAX_DISTANCE = 64.0;
    /** A cat that follows its owner walks closer at 10 blocks and teleports at 12. */
    private static final double FOLLOW_DISTANCE = 16.0;

    private final EntityEnderman enderman;

    AICalmedByCat(EntityEnderman enderman) {
        this.enderman = enderman;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        // An enderman that was just hit defends itself.
        if (!ManyTweaksConfig.scaredEndermen.enabled || !ManyTweaksConfig.scaredEndermen.catsProtectOwner
                || enderman.getRevengeTarget() != null) {
            return false;
        }
        for (EntityPlayer player : enderman.world.playerEntities) {
            if (isLookedAtBy(player) && isFollowedByCat(player)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void startExecuting() {
        if (enderman.getAttackTarget() instanceof EntityPlayer) {
            enderman.setAttackTarget(null);
        }
    }

    /** The same check that vanilla makes. */
    private boolean isLookedAtBy(EntityPlayer player) {
        Vec3d toEyes = new Vec3d(enderman.posX - player.posX,
                enderman.posY + enderman.getEyeHeight() - player.posY - player.getEyeHeight(), enderman.posZ - player.posZ);
        double distance = toEyes.length();
        return distance < MAX_DISTANCE && !player.isSpectator()
                && player.getLook(1.0F).dotProduct(toEyes.normalize()) > 1.0 - 0.025 / distance && player.canEntityBeSeen(enderman);
    }

    private static boolean isFollowedByCat(EntityPlayer player) {
        return !player.world.getEntitiesWithinAABB(EntityOcelot.class, player.getEntityBoundingBox().grow(FOLLOW_DISTANCE),
                cat -> cat.isEntityAlive() && cat.isTamed() && !cat.isSitting() && cat.isOwner(player)).isEmpty();
    }
}
