package com.michaelsebero.manytweaks.cats;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import com.michaelsebero.manytweaks.Network;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Whenever a cat sits down, chance decides whether it loafs until it gets up again. */
@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
public final class CatLoafing {

    /** Missing while a cat is not sitting. */
    private static final String LOAF = "manytweaks:loaf";

    private CatLoafing() { }

    public static boolean isLoafing(EntityOcelot cat) {
        return ManyTweaksConfig.loafingCats.enabled && cat.isSitting() && cat.getEntityData().getBoolean(LOAF);
    }

    public static void setClientLoafing(EntityOcelot cat, boolean loafing) {
        cat.getEntityData().setBoolean(LOAF, loafing);
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntity() instanceof EntityOcelot) || event.getEntity().world.isRemote) {
            return;
        }
        EntityOcelot cat = (EntityOcelot) event.getEntity();
        NBTTagCompound data = cat.getEntityData();
        if (cat.isSitting() == data.hasKey(LOAF)) {
            return;
        }
        if (cat.isSitting()) {
            data.setBoolean(LOAF, ManyTweaksConfig.loafingCats.enabled
                    && cat.getRNG().nextInt(100) < ManyTweaksConfig.loafingCats.chancePercent);
        } else {
            data.removeTag(LOAF);
        }
        Network.CHANNEL.sendToAllTracking(new LoafMessage(cat.getEntityId(), data.getBoolean(LOAF)), cat);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof EntityOcelot && event.getEntityPlayer() instanceof EntityPlayerMP
                && isLoafing((EntityOcelot) event.getTarget())) {
            Network.CHANNEL.sendTo(new LoafMessage(event.getTarget().getEntityId(), true), (EntityPlayerMP) event.getEntityPlayer());
        }
    }
}
