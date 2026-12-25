package com.michaelsebero.manytweaks;

import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.michaelsebero.manytweaks.slimes.ColoredSlimeball;
import com.michaelsebero.manytweaks.wolves.PackChunks;
import com.michaelsebero.manytweaks.wolves.WolfPack;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkCheckHandler;
import net.minecraftforge.fml.relauncher.Side;

@Mod(modid = ManyTweaks.MOD_ID, name = ManyTweaks.MOD_NAME, version = Tags.VERSION, acceptedMinecraftVersions = "[1.12.2]")
public class ManyTweaks {

    public static final String MOD_ID   = "manytweaks";
    public static final String MOD_NAME = "Many Tweaks";

    public static final Logger LOG = LogManager.getLogger(MOD_ID);

    @Mod.Instance
    public static ManyTweaks instance;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Network.register();
        WolfPack.register();
        PackChunks.register();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        ColoredSlimeball.addRecipes();
    }

    /** A client can use the mod on any server, but a server that has it needs clients that know its item. */
    @NetworkCheckHandler
    public boolean accepts(Map<String, String> remoteMods, Side remote) {
        return remote.isServer() || remoteMods.containsKey(MOD_ID);
    }
}
