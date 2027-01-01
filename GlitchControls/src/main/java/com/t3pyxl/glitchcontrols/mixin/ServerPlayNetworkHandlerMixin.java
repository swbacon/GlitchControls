package com.t3pyxl.glitchcontrols.mixin;

import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerPlayNetworkHandlerMixin {
    @Shadow public net.minecraft.server.network.ServerPlayerEntity player;

    @Inject(method = "onPlayerAction", at = @At("HEAD"), cancellable = true)
    private void glitchcontrols$handleOffhandKey(PlayerActionC2SPacket packet, CallbackInfo ci) {
        if (packet.getAction() != PlayerActionC2SPacket.Action.SWAP_ITEM_WITH_OFFHAND) {
            return;
        }

        // F is intercepted so it never swaps the player's real offhand item.
        ci.cancel();

        // Sneaking when the packet arrives selects slot 2; otherwise slot 1.
        // These messages are a temporary verification while we wire the datapack abilities.
        if (this.player.isSneaking()) {
            this.player.sendMessage(Text.literal("§b[Glitch] Shift+F detected — Slot 2"), true);
        } else {
            this.player.sendMessage(Text.literal("§d[Glitch] F detected — Slot 1"), true);
        }
    }
}
