package dev.worldprompt.mixin;

import dev.worldprompt.Wand;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class WandScrollMixin {
    // Intercept vanilla hotbar scroll only, after UI and spectator processing.
    @Inject(method = "onScroll(JDD)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;setSelectedSlot(I)V"), cancellable = true)
    private void worldprompt$height(long window, double x, double y, CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        var connection = mc.getConnection();
        if (mc.player == null || connection == null || y == 0 || !mc.hasShiftDown()
                || !Wand.marked(mc.player.getMainHandItem())) return;
        if (connection.getCommands().getRoot().getChild("wp") == null) return;
        ci.cancel();
        connection.sendCommand(y > 0 ? "wp height up" : "wp height down");
    }
}
