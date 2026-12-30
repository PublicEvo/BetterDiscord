package betterdiscord.mixin;

import betterdiscord.fabric.Named;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MouseHandler.class, remap = false)
public class MouseMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), remap = false)
    private void betterdiscord$wheel(long window, double x, double y, CallbackInfo info) { Named.wheel += y; }
}
