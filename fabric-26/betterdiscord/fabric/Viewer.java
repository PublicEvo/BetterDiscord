package betterdiscord.fabric;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Holds the mouse while a picture is looked at; the picture itself is drawn over it. */
public class Viewer extends Screen {
    public Viewer(Component title) { super(title); }
    /** Closed by Escape. */
    @Override public void onClose() { Named.closeView(); }
    @Override public boolean isPauseScreen() { return false; }
}
