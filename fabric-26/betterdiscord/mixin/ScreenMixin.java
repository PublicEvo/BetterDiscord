package betterdiscord.mixin;

import betterdiscord.fabric.Named;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Screen.class, remap = false)
public class ScreenMixin {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"), remap = false)
    private void betterdiscord$frame(GuiGraphicsExtractor graphics, int x, int y, float delta, CallbackInfo info) { Named.frame(graphics, true); }
}
