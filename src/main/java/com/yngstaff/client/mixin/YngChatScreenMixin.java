package com.yngstaff.client.mixin;

import com.yngstaff.client.chat.YngChatTargetResolver;
import com.yngstaff.client.ui.YngPlayerContextScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
abstract class YngChatScreenMixin {
    @Inject(method = "mouseClicked", at = @At("TAIL"), cancellable = true)
    private void yng$openNicknameContext(Click click, boolean doubled,
                                         CallbackInfoReturnable<Boolean> cir) {
        if (click.button() != 0 || Boolean.TRUE.equals(cir.getReturnValue())) return;
        MinecraftClient client = MinecraftClient.getInstance();
        YngChatTargetResolver.Target target = YngChatTargetResolver.find(client, click.x(), click.y());
        if (target == null) return;
        client.setScreen(new YngPlayerContextScreen((Screen) (Object) this, target.nickname(), target.visibleMessage()));
        cir.setReturnValue(true);
    }
}
