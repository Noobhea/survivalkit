package dev.sk.mixin;

import dev.sk.SurvivalKit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Player.class)
public class PlayerMixin {
    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float sk$hunger(float amount) {
        if ((Object) this instanceof ServerPlayer p && p.getUUID().equals(SurvivalKit.host))
            return (float) (amount * SurvivalKit.config.hunger);
        return amount;
    }
}
