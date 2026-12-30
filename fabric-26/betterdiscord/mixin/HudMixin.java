package betterdiscord.mixin;

import betterdiscord.fabric.Named;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The bars and the chat are in Gui in 26.1 and in Hud since 26.2. */
@Pseudo
@Mixin(targets = {"net.minecraft.client.gui.Gui", "net.minecraft.client.gui.Hud"}, remap = false)
public class HudMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"), remap = false, require = 0, expect = 0)
    private void betterdiscord$frame(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo info) { Named.frame(graphics, false); }
}
