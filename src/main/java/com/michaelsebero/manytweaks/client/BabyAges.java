package com.michaelsebero.manytweaks.client;

import com.michaelsebero.manytweaks.babies.BabyGrowth;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;

public final class BabyAges {

    private BabyAges() { }

    public static void receive(int entityId, int age, int childhood) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            Entity entity = mc.world == null ? null : mc.world.getEntityByID(entityId);
            if (entity instanceof EntityAgeable) {
                BabyGrowth.setClientAge((EntityAgeable) entity, age, childhood);
            }
        });
    }
}
