package betterdiscord.forge;

import betterdiscord.BetterDiscord;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;

/** Forge 1.8 to 1.12.2. */
@Mod(modid = BetterDiscord.ID, name = "BetterDiscord", version = BetterDiscord.VERSION, acceptedMinecraftVersions = "[1.8,1.13)", acceptableRemoteVersions = "*")
public class NewForge {
    @Mod.EventHandler
    public void init(FMLInitializationEvent event) throws Exception {
        if (!event.getSide().toString().equals("CLIENT")) return;
        Classic.sender = new Netty("net.minecraftforge.fml");
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new NewTicks());
    }
}
