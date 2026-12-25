package com.michaelsebero.manytweaks.wolves;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Keeps the chunks around an alpha loaded, so that its pack goes on roaming when no player is near. */
@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
public final class PackChunks {

    private static final int UPDATE_INTERVAL = 20;
    /** After a restart, the pack may take a moment to be loaded. */
    private static final int ALONE_TICKS = 600;
    private static final List<PackChunks> LOADED = new ArrayList<>();

    private final EntityWolf alpha;
    private final ForgeChunkManager.Ticket ticket;
    private int aloneTicks;

    private PackChunks(EntityWolf alpha, ForgeChunkManager.Ticket ticket) {
        this.alpha = alpha;
        this.ticket = ticket;
    }

    /** Forge brings back the tickets, and with them the alphas, when a world is loaded. */
    public static void register() {
        ForgeChunkManager.setForcedChunkLoadingCallback(ManyTweaks.instance, (tickets, world) -> {
            for (ForgeChunkManager.Ticket ticket : tickets) {
                Entity entity = ticket.getEntity();
                if (entity instanceof EntityWolf) {
                    PackChunks chunks = new PackChunks((EntityWolf) entity, ticket);
                    LOADED.add(chunks);
                    // Claimed at once, because Minecraft may unload unclaimed chunks before the first update.
                    chunks.claim();
                } else {
                    ForgeChunkManager.releaseTicket(ticket);
                }
            }
        });
    }

    static void keepLoaded(EntityWolf alpha) {
        if (!ManyTweaksConfig.wolfPacks.loadChunks || LOADED.size() >= ManyTweaksConfig.wolfPacks.maxLoadedPacks) {
            return;
        }
        for (PackChunks loaded : LOADED) {
            if (loaded.alpha == alpha) {
                return;
            }
        }
        if (Trail.distanceToUnexplored(alpha.world, new BlockPos(alpha)) < Trail.FAR) {
            return;
        }
        ForgeChunkManager.Ticket ticket = ForgeChunkManager.requestTicket(ManyTweaks.instance, alpha.world, ForgeChunkManager.Type.ENTITY);
        if (ticket != null) {
            ticket.bindEntity(alpha);
            PackChunks chunks = new PackChunks(alpha, ticket);
            LOADED.add(chunks);
            chunks.follow();
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote || event.world.getTotalWorldTime() % UPDATE_INTERVAL != 0) {
            return;
        }
        int allowed = ManyTweaksConfig.wolfPacks.loadChunks ? ManyTweaksConfig.wolfPacks.maxLoadedPacks : 0;
        Iterator<PackChunks> iterator = LOADED.iterator();
        for (int i = 0; iterator.hasNext(); i++) {
            PackChunks chunks = iterator.next();
            if (chunks.ticket.world != event.world) {
                continue;
            }
            if (i < allowed && chunks.isNeeded()) {
                chunks.follow();
            } else {
                iterator.remove();
                ForgeChunkManager.releaseTicket(chunks.ticket);
            }
        }
    }

    /** The tickets themselves are saved with the world. */
    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (!event.getWorld().isRemote) {
            LOADED.removeIf(chunks -> chunks.ticket.world == event.getWorld());
        }
    }

    private boolean isNeeded() {
        aloneTicks = WolfPack.of(alpha).getMembers().isEmpty() ? aloneTicks + UPDATE_INTERVAL : 0;
        return alpha.world == ticket.world && alpha.isAddedToWorld() && WolfPack.isAlpha(alpha) && aloneTicks < ALONE_TICKS;
    }

    private void follow() {
        claim();
        ChunkProviderServer provider = ((WorldServer) ticket.world).getChunkProvider();
        for (ChunkPos chunk : ticket.getChunkList()) {
            if (provider.getLoadedChunk(chunk.x, chunk.z) == null) {
                provider.loadChunk(chunk.x, chunk.z, () -> { });
            }
        }
    }

    private void claim() {
        ChunkProviderServer provider = ((WorldServer) ticket.world).getChunkProvider();
        int centerX = MathHelper.floor(alpha.posX) >> 4;
        int centerZ = MathHelper.floor(alpha.posZ) >> 4;
        int radius = ticket.getMaxChunkListDepth() >= 25 ? 2 : ticket.getMaxChunkListDepth() >= 9 ? 1 : 0;
        Set<ChunkPos> wanted = new HashSet<>();
        for (int x = centerX - radius; x <= centerX + radius; x++) {
            for (int z = centerZ - radius; z <= centerZ + radius; z++) {
                if (provider.isChunkGeneratedAt(x, z)) {
                    wanted.add(new ChunkPos(x, z));
                }
            }
        }
        for (ChunkPos old : new ArrayList<>(ticket.getChunkList())) {
            if (!wanted.contains(old)) {
                ForgeChunkManager.unforceChunk(ticket, old);
            }
        }
        for (ChunkPos chunk : wanted) {
            if (!ticket.getChunkList().contains(chunk)) {
                ForgeChunkManager.forceChunk(ticket, chunk);
            }
        }
    }
}
