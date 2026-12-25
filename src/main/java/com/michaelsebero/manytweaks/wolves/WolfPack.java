package com.michaelsebero.manytweaks.wolves;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** What a wolf knows about its pack. The alpha keeps the list of members. */
public final class WolfPack {

    @CapabilityInject(WolfPack.class)
    private static Capability<WolfPack> capability;

    private static final int UPDATE_INTERVAL = 20;
    private static final int LOST_TICKS = 100;
    private static final double JOIN_DISTANCE = 24.0;
    private static final double LEAVE_DISTANCE = 64.0;

    private UUID alphaId;
    private BlockPos home = BlockPos.ORIGIN;
    private long fullUntil;

    private final List<EntityWolf> members = new ArrayList<>();
    private int lostTicks;
    /** Whether this wolf attacks something only because another member does. */
    boolean joinedHunt;

    private WolfPack() { }

    public static void register() {
        CapabilityManager.INSTANCE.register(WolfPack.class, new Capability.IStorage<WolfPack>() {
            @Override
            public NBTBase writeNBT(Capability<WolfPack> type, WolfPack pack, EnumFacing side) {
                return pack.write();
            }

            @Override
            public void readNBT(Capability<WolfPack> type, WolfPack pack, EnumFacing side, NBTBase tag) {
                pack.read((NBTTagCompound) tag);
            }
        }, WolfPack::new);
    }

    static WolfPack of(EntityWolf wolf) {
        return wolf.getCapability(capability, null);
    }

    static boolean isWild(EntityWolf wolf) {
        return ManyTweaksConfig.wolfPacks.enabled && wolf.isEntityAlive() && !wolf.isTamed();
    }

    static boolean isAlpha(EntityWolf wolf) {
        return isWild(wolf) && wolf.getUniqueID().equals(of(wolf).alphaId);
    }

    /** @return the alpha of this wolf's pack, which may be the wolf itself, or null if there is none nearby */
    static EntityWolf getAlpha(EntityWolf wolf) {
        UUID id = of(wolf).alphaId;
        if (id == null || !isWild(wolf)) {
            return null;
        }
        Entity alpha = ((WorldServer) wolf.world).getEntityFromUuid(id);
        return alpha instanceof EntityWolf && isAlpha((EntityWolf) alpha) ? (EntityWolf) alpha : null;
    }

    /** Only up to date for an alpha. Does not contain the alpha itself. */
    List<EntityWolf> getMembers() {
        return members;
    }

    BlockPos getHome() {
        return home;
    }

    /** A pack that has just eaten leaves animals alone, or it would empty the land it roams. */
    static boolean isFull(EntityWolf wolf) {
        EntityWolf alpha = getAlpha(wolf);
        return alpha != null && of(alpha).fullUntil > wolf.world.getTotalWorldTime();
    }

    private void update(EntityWolf wolf) {
        if (!isWild(wolf)) {
            alphaId = null;
            members.clear();
            return;
        }
        if (isAlpha(wolf)) {
            members.clear();
            members.addAll(wolf.world.getEntitiesWithinAABB(EntityWolf.class, wolf.getEntityBoundingBox().grow(LEAVE_DISTANCE),
                    other -> other != wolf && isWild(other) && wolf.getUniqueID().equals(of(other).alphaId)));
            if (members.isEmpty()) {
                joinNearbyPack(wolf);
            } else {
                PackChunks.keepLoaded(wolf);
            }
            return;
        }
        EntityWolf alpha = getAlpha(wolf);
        if (alpha != null && alpha.getDistance(wolf) <= LEAVE_DISTANCE) {
            lostTicks = 0;
            return;
        }
        lostTicks += UPDATE_INTERVAL;
        if ((alphaId == null || lostTicks >= LOST_TICKS) && !joinNearbyPack(wolf)) {
            alphaId = wolf.isChild() ? null : wolf.getUniqueID();
            home = new BlockPos(wolf);
            lostTicks = 0;
        }
    }

    private boolean joinNearbyPack(EntityWolf wolf) {
        EntityWolf nearest = null;
        for (EntityWolf other : wolf.world.getEntitiesWithinAABB(EntityWolf.class, wolf.getEntityBoundingBox().grow(JOIN_DISTANCE))) {
            if (other != wolf && isAlpha(other) && of(other).members.size() + 1 < ManyTweaksConfig.wolfPacks.maxSize
                    && (nearest == null || wolf.getDistanceSq(other) < wolf.getDistanceSq(nearest))) {
                nearest = other;
            }
        }
        if (nearest == null) {
            return false;
        }
        alphaId = nearest.getUniqueID();
        lostTicks = 0;
        of(nearest).members.add(wolf);
        return true;
    }

    private NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        if (alphaId != null) {
            tag.setUniqueId("alpha", alphaId);
            tag.setLong("home", home.toLong());
            tag.setLong("fullUntil", fullUntil);
        }
        return tag;
    }

    private void read(NBTTagCompound tag) {
        alphaId = tag.hasUniqueId("alpha") ? tag.getUniqueId("alpha") : null;
        home = BlockPos.fromLong(tag.getLong("home"));
        fullUntil = tag.getLong("fullUntil");
    }

    @Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
    public static final class Events {

        private Events() { }

        @SubscribeEvent
        public static void onAttach(AttachCapabilitiesEvent<Entity> event) {
            if (event.getObject() instanceof EntityWolf) {
                event.addCapability(new ResourceLocation(ManyTweaks.MOD_ID, "pack"), new Provider());
            }
        }

        @SubscribeEvent
        public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
            Entity entity = event.getEntity();
            if (entity instanceof EntityWolf && !entity.world.isRemote
                    && (entity.ticksExisted + entity.getEntityId()) % UPDATE_INTERVAL == 0) {
                of((EntityWolf) entity).update((EntityWolf) entity);
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onDeath(LivingDeathEvent event) {
            Entity killer = event.getSource().getTrueSource();
            if (event.getEntity() instanceof EntityAnimal && killer instanceof EntityWolf && !killer.world.isRemote) {
                EntityWolf alpha = getAlpha((EntityWolf) killer);
                if (alpha != null) {
                    of(alpha).fullUntil = alpha.world.getTotalWorldTime() + ManyTweaksConfig.wolfPacks.fullMinutes * 1200L;
                }
            }
        }
    }

    private static final class Provider implements ICapabilitySerializable<NBTTagCompound> {

        private final WolfPack pack = new WolfPack();

        @Override
        public boolean hasCapability(Capability<?> type, EnumFacing side) {
            return type == capability;
        }

        @Override
        public <T> T getCapability(Capability<T> type, EnumFacing side) {
            return type == capability ? capability.cast(pack) : null;
        }

        @Override
        public NBTTagCompound serializeNBT() {
            return pack.write();
        }

        @Override
        public void deserializeNBT(NBTTagCompound tag) {
            pack.read(tag);
        }
    }
}
