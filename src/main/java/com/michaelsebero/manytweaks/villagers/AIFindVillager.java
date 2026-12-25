package com.michaelsebero.manytweaks.villagers;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIFindEntityNearest;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.DamageSource;

/** For slimes, ghasts and other mobs that are not an EntityCreature. */
final class AIFindVillager extends EntityAIFindEntityNearest {

    private final EntityLiving mob;

    AIFindVillager(EntityLiving mob) {
        super(mob, EntityVillager.class);
        this.mob = mob;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        return mob.getAttackTarget() == null && mob.getRNG().nextInt(10) == 0
                && VillagerHandler.attacksVillagers(mob) && super.shouldExecute();
    }

    @Override
    public boolean shouldContinueExecuting() {
        return VillagerHandler.attacksVillagers(mob) && super.shouldContinueExecuting();
    }

    @Override
    public void updateTask() {
        if (mob instanceof EntitySlime) {
            touch((EntitySlime) mob, mob.getAttackTarget());
        }
    }

    /** Slimes only hurt players and iron golems on contact, so villagers need their own check. */
    private static void touch(EntitySlime slime, EntityLivingBase target) {
        boolean magma = slime instanceof EntityMagmaCube;
        if (!(target instanceof EntityVillager) || slime.isSmallSlime() && !magma) {
            return;
        }
        if (slime.getEntityBoundingBox().grow(0.1).intersects(target.getEntityBoundingBox()) && slime.canEntityBeSeen(target)
                && target.attackEntityFrom(DamageSource.causeMobDamage(slime), slime.getSlimeSize() + (magma ? 2 : 0))) {
            slime.playSound(SoundEvents.ENTITY_SLIME_ATTACK, 1.0F,
                    (slime.getRNG().nextFloat() - slime.getRNG().nextFloat()) * 0.2F + 1.0F);
        }
    }
}
