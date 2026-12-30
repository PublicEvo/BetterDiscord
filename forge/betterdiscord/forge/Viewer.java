package betterdiscord.forge;

import net.minecraft.client.gui.GuiScreen;

/** Holds the mouse while a picture is looked at; the picture itself is drawn after the screens. */
public class Viewer extends GuiScreen {
    @Override public void func_73863_a(int mouseX, int mouseY, float part) {}
    @Override protected void func_73869_a(char c, int key) { if (key == 1) Classic.closeView(); }
}
