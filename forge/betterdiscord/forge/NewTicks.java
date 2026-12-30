package betterdiscord.forge;

import betterdiscord.BetterDiscord;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class NewTicks {
    @SubscribeEvent public void client(TickEvent.ClientTickEvent e) { if (e.phase == TickEvent.Phase.END) Classic.tick(); }
    @SubscribeEvent public void render(TickEvent.RenderTickEvent e) { if (e.phase == TickEvent.Phase.END) Classic.drawn(); }
}
