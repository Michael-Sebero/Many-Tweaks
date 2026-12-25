package com.michaelsebero.manytweaks;

import com.michaelsebero.manytweaks.babies.AgeMessage;
import com.michaelsebero.manytweaks.cats.LoafMessage;
import com.michaelsebero.manytweaks.slimes.ColorMessage;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class Network {

    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(ManyTweaks.MOD_ID);

    private Network() { }

    static void register() {
        CHANNEL.registerMessage(ServerRules.Handler.class, ServerRules.Message.class, 0, Side.CLIENT);
        CHANNEL.registerMessage(AgeMessage.Handler.class, AgeMessage.class, 1, Side.CLIENT);
        CHANNEL.registerMessage(ColorMessage.Handler.class, ColorMessage.class, 2, Side.CLIENT);
        CHANNEL.registerMessage(LoafMessage.Handler.class, LoafMessage.class, 3, Side.CLIENT);
    }
}
