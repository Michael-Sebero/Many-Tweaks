package com.michaelsebero.manytweaks.villagers;

import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.passive.EntityVillager;

final class AIFleeHostile<T extends EntityLiving> extends EntityAIAvoidEntity<T> {

    AIFleeHostile(EntityVillager villager, Class<T> mobClass) {
        super(villager, mobClass, mob -> !VillagerHandler.isPeaceful(mob), 16.0F, 0.8, 1.33);
    }

    @Override
    public boolean shouldExecute() {
        return ManyTweaksConfig.villagers.enabled && ManyTweaksConfig.villagers.villagersFlee && super.shouldExecute();
    }
}
