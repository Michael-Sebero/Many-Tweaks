package com.michaelsebero.manytweaks;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Tells clients which of the tweaks that need both sides are on at the server. All are off where the server lacks the mod. */
@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
public final class ServerRules {

    private static volatile boolean noclip;
    private static volatile boolean babiesGrow;

    private ServerRules() { }

    /** A server without noclip would keep pulling players back out of walls. */
    public static boolean allowsNoclip() {
        return noclip;
    }

    public static boolean babiesGrow() {
        return babiesGrow;
    }

    public static void sendToAll() {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server != null && server.isServerRunning()) {
            server.addScheduledTask(() -> Network.CHANNEL.sendToAll(Message.current()));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            Network.CHANNEL.sendTo(Message.current(), (EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public static void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        noclip = false;
        babiesGrow = false;
    }

    public static final class Message implements IMessage {

        private boolean noclip;
        private boolean babiesGrow;

        public Message() { }

        static Message current() {
            Message message = new Message();
            message.noclip = ManyTweaksConfig.creativeNoclip.enabled;
            message.babiesGrow = ManyTweaksConfig.babyMobs.enabled && ManyTweaksConfig.babyMobs.growGradually;
            return message;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            noclip = buf.readBoolean();
            babiesGrow = buf.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(noclip);
            buf.writeBoolean(babiesGrow);
        }
    }

    public static final class Handler implements IMessageHandler<Message, IMessage> {

        @Override
        public IMessage onMessage(Message message, MessageContext context) {
            noclip = message.noclip;
            babiesGrow = message.babiesGrow;
            return null;
        }
    }
}
