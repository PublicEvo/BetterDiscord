package betterdiscord.fabric;

import net.minecraft.class_2561;
import net.minecraft.class_437;

/** Holds the mouse while a picture is looked at; the picture itself is drawn after the screens. */
public class Viewer extends class_437 {
    public Viewer(class_2561 title) { super(title); }
    /** Closed by Escape. */
    @Override public void method_25419() { Modern.closeView(); }
    /** Whether the game stands still behind it. */
    @Override public boolean method_25421() { return false; }
}
