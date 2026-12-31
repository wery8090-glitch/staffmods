package com.yngstaff.client.mixin;

import com.yngstaff.client.YngStaffClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
abstract class PlayerNameTagMixin {
    @Inject(method = "hasLabel", at = @At("HEAD"), cancellable = true)
    private void yng$showLoadedPlayerNames(Entity entity, double squaredDistance, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof PlayerEntity && entity != MinecraftClient.getInstance().player
                && YngStaffClient.showPlayerNames()) {
            cir.setReturnValue(true);
        }
    }
}
