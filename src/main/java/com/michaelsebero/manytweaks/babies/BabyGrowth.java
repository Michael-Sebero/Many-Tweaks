package com.michaelsebero.manytweaks.babies;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import com.michaelsebero.manytweaks.Network;
import com.michaelsebero.manytweaks.ServerRules;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Works for every mob that uses vanilla's growing age, which includes animals from other mods. */
@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
public final class BabyGrowth {

    /** Mods may give their young a longer or shorter childhood than vanilla, so each baby's own is kept. */
    private static final String CHILDHOOD = "manytweaks:childhood";
    private static final String CLIENT_AGE = "manytweaks:age";
    private static final String SHOWN_AGE = "manytweaks:shownAge";
    private static final int SEND_INTERVAL = 40;
    private static final float HITBOX_STEPS = 40.0F;

    private BabyGrowth() { }

    public static boolean appliesTo(Entity entity) {
        if (!ManyTweaksConfig.babyMobs.enabled) {
            return false;
        }
        ResourceLocation key = EntityList.getKey(entity);
        if (key == null || !(entity instanceof EntityAgeable) && !key.getNamespace().equals("minecraft")) {
            return false;
        }
        for (String excluded : ManyTweaksConfig.babyMobs.excludedMobs) {
            String id = excluded.trim();
            if (id.equals(key.toString()) || id.equals(key.getNamespace() + ":*")) {
                return false;
            }
        }
        return true;
    }

    private static boolean isGrowing(EntityAgeable baby) {
        return ManyTweaksConfig.babyMobs.growGradually && (!baby.world.isRemote || ServerRules.babiesGrow()) && appliesTo(baby);
    }

    /** @return 0 for a newborn, close to 1 just before it is an adult */
    public static float progress(Entity entity) {
        if (!(entity instanceof EntityAgeable) || !isGrowing((EntityAgeable) entity)) {
            return 0.0F;
        }
        NBTTagCompound data = entity.getEntityData();
        int childhood = data.getInteger(CHILDHOOD);
        if (childhood <= 0) {
            return 0.0F;
        }
        int age = entity.world.isRemote ? data.getInteger(SHOWN_AGE) : ((EntityAgeable) entity).getGrowingAge();
        return MathHelper.clamp(1.0F + (float) age / childhood, 0.0F, 1.0F);
    }

    /** In steps, because the server moves a mob each time its hitbox gets wider. */
    static float hitboxProgress(EntityAgeable baby) {
        return (float) Math.floor(progress(baby) * HITBOX_STEPS) / HITBOX_STEPS;
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntity() instanceof EntityAgeable)) {
            return;
        }
        EntityAgeable baby = (EntityAgeable) event.getEntity();
        int age = baby.getGrowingAge();
        if (age >= 0) {
            return;
        }
        if (baby.world.isRemote) {
            updateClientAge(baby);
        } else if (isGrowing(baby)) {
            NBTTagCompound data = baby.getEntityData();
            if (-age > data.getInteger(CHILDHOOD)) {
                data.setInteger(CHILDHOOD, -age);
            }
            if ((baby.ticksExisted + baby.getEntityId()) % SEND_INTERVAL == 0) {
                Network.CHANNEL.sendToAllTracking(messageFor(baby), baby);
            }
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof EntityAgeable && event.getEntityPlayer() instanceof EntityPlayerMP) {
            EntityAgeable baby = (EntityAgeable) event.getTarget();
            if (baby.getGrowingAge() < 0 && isGrowing(baby)) {
                Network.CHANNEL.sendTo(messageFor(baby), (EntityPlayerMP) event.getEntityPlayer());
            }
        }
    }

    private static AgeMessage messageFor(EntityAgeable baby) {
        return new AgeMessage(baby.getEntityId(), baby.getGrowingAge(), baby.getEntityData().getInteger(CHILDHOOD));
    }

    public static void setClientAge(EntityAgeable baby, int age, int childhood) {
        NBTTagCompound data = baby.getEntityData();
        boolean first = !data.hasKey(CLIENT_AGE);
        data.setInteger(CLIENT_AGE, age);
        data.setInteger(CHILDHOOD, childhood);
        if (first) {
            data.setInteger(SHOWN_AGE, age);
            baby.setScaleForAge(baby.isChild());
        }
    }

    /** Feeding a baby makes it older at once, so the shown age catches up over about a second. */
    private static void updateClientAge(EntityAgeable baby) {
        NBTTagCompound data = baby.getEntityData();
        if (data.hasKey(CLIENT_AGE)) {
            int age = Math.min(data.getInteger(CLIENT_AGE) + 1, -1);
            int shown = data.getInteger(SHOWN_AGE) + 1;
            data.setInteger(CLIENT_AGE, age);
            data.setInteger(SHOWN_AGE, Math.min(shown + (age - shown) / 8, -1));
            if (baby.ticksExisted % 20 == 0) {
                baby.setScaleForAge(baby.isChild());
            }
        }
    }
}
