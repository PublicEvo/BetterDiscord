package betterdiscord.mixin;

import betterdiscord.fabric.Modern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The finished picture on its way to the screen; F2 takes it from here as well. */
@Pseudo
@Mixin(targets = "net.minecraft.class_276", remap = false)
public class FramebufferMixin {
    @Inject(method = "method_1237", at = @At("HEAD"), remap = false)
    private void betterdiscord$frame(CallbackInfo info) { Modern.frame(this); }
}
