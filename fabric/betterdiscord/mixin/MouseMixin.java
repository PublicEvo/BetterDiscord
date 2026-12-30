package betterdiscord.mixin;

import betterdiscord.fabric.Modern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.minecraft.class_312", remap = false)
public class MouseMixin {
    @Inject(method = "method_1598", at = @At("HEAD"), remap = false)
    private void betterdiscord$wheel(long window, double x, double y, CallbackInfo info) { Modern.wheel += y; }
}
