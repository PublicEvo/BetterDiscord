package betterdiscord.fabric;

import net.fabricmc.api.ClientModInitializer;

public final class Start implements ClientModInitializer {
    @Override public void onInitializeClient() { Modern.start(); }
}
