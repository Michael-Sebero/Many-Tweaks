package com.michaelsebero.manytweaks.client;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.noclip.CreativeNoclip;
import net.minecraftforge.client.event.PlayerSPPushOutOfBlocksEvent;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID, value = Side.CLIENT)
public final class NoclipView {

    private NoclipView() { }

    @SubscribeEvent
    public static void onPushOutOfBlocks(PlayerSPPushOutOfBlocksEvent event) {
        if (CreativeNoclip.isActive(event.getEntityPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockOverlay(RenderBlockOverlayEvent event) {
        if (event.getOverlayType() == RenderBlockOverlayEvent.OverlayType.BLOCK
                && CreativeNoclip.isActive(event.getPlayer())) {
            event.setCanceled(true);
        }
    }
}
