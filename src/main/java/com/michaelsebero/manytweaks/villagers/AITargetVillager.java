package com.michaelsebero.manytweaks.villagers;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.passive.EntityVillager;

final class AITargetVillager extends EntityAINearestAttackableTarget<EntityVillager> {

    AITargetVillager(EntityCreature mob) {
        super(mob, EntityVillager.class, false);
    }

    @Override
    public boolean shouldExecute() {
        return VillagerHandler.attacksVillagers(taskOwner) && super.shouldExecute();
    }

    @Override
    public boolean shouldContinueExecuting() {
        return VillagerHandler.attacksVillagers(taskOwner) && super.shouldContinueExecuting();
    }
}
