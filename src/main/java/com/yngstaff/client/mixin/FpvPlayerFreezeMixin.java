package com.yngstaff.client.mixin;

import com.yngstaff.client.FpvController;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
abstract class FpvPlayerFreezeMixin {
    @Inject(method = "tickMovement", at = @At("HEAD"), cancellable = true)
    private void yngstaff$freezePlayerMovement(CallbackInfo ci) {
        if (!FpvController.isActive()) return;
        ci.cancel();
    }

    @Inject(method = "sendMovementPackets", at = @At("HEAD"), cancellable = true)
    private void yngstaff$stopMovementPackets(CallbackInfo ci) {
        if (FpvController.isActive()) ci.cancel();
    }
}
