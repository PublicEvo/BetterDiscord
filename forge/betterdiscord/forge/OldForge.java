package betterdiscord.forge;

import betterdiscord.BetterDiscord;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;

/** Forge 1.6.4 to 1.7.10. Later versions do not look at this annotation. */
@Mod(modid = BetterDiscord.ID, name = "BetterDiscord", version = BetterDiscord.VERSION, acceptedMinecraftVersions = "[1.6,1.8)", acceptableRemoteVersions = "*")
public class OldForge {

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) throws Exception {
        if (!event.getSide().toString().equals("CLIENT") || Classic.sender != null) return;
        boolean first;
        try { Class.forName("cpw.mods.fml.common.gameevent.TickEvent"); first = false; } catch (ClassNotFoundException e) { first = true; }
        if (first) { Classic.sender = new Fml164(); return; }
        Classic.sender = new Netty("cpw.mods.fml");
        OldTicks.register();
    }
}
