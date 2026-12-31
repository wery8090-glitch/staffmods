package com.yngstaff.client.mixin;

import com.yngstaff.client.FpvController;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class FpvMouseLookMixin {
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void yngstaff$routeFpvLook(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (FpvController.isActive() && (Object) this == client.player) {
            FpvController.lookDelta(cursorDeltaX, cursorDeltaY);
            ci.cancel();
        }
    }
}
