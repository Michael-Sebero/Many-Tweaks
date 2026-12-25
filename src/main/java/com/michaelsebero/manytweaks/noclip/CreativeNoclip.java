package com.michaelsebero.manytweaks.noclip;

import java.util.List;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import com.michaelsebero.manytweaks.ServerRules;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.world.GetCollisionBoxesEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
public final class CreativeNoclip {

    private CreativeNoclip() { }

    public static boolean isActive(EntityPlayer player) {
        return ManyTweaksConfig.creativeNoclip.enabled && player.capabilities.isCreativeMode && !player.isRiding()
                && (!player.world.isRemote || ServerRules.allowsNoclip());
    }

    /** Leaves a creative player only the boxes that act as floor: those below the feet, and steps while walking. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGetCollisionBoxes(GetCollisionBoxesEvent event) {
        List<AxisAlignedBB> boxes = event.getCollisionBoxesList();
        if (!(event.getEntity() instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntity();
        // Before joining the world, the game uses this to look for a free place to spawn the player.
        if (!player.isAddedToWorld() || !isActive(player)) {
            return;
        }
        World world = event.getWorld();
        AxisAlignedBB body = player.getEntityBoundingBox();
        if (world.isRemote && world.getChunk(new BlockPos(player)).isEmpty()) {
            // The terrain has not arrived yet. The server would no longer pull a player who fell back out of the ground.
            boxes.add(new AxisAlignedBB(body.minX - 1.0, body.minY - 1.0, body.minZ - 1.0,
                    body.maxX + 1.0, body.minY, body.maxZ + 1.0));
            return;
        }
        double floor = body.minY + 1.0E-4;
        // The server only checks where the client ended up, so steps and ladders are left to the client.
        if (world.isRemote && !player.capabilities.isFlying) {
            if (player.isOnLadder()) {
                return;
            }
            if (player.onGround) {
                floor += player.stepHeight;
            }
        }
        double top = floor;
        boxes.removeIf(box -> box.maxY > top && isInsideBorder(world, box));
    }

    private static boolean isInsideBorder(World world, AxisAlignedBB box) {
        return world.getWorldBorder().contains(new BlockPos(box.getCenter()));
    }
}
