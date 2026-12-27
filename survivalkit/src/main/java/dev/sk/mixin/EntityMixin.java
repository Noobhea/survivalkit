package dev.sk.mixin;

import dev.sk.SurvivalKit;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityMixin {
    /** In freecam, mouse movement turns the camera instead of the player. */
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void sk$turn(double x, double y, CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer && SurvivalKit.camera != null) {
            SurvivalKit.camera.turn(x, y);
            ci.cancel();
        }
    }
}
