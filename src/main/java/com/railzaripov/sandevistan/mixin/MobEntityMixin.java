package com.railzaripov.sandevistan.mixin;

import com.railzaripov.sandevistan.SandevistanMod;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public abstract class MobEntityMixin {
    /**
     * Freeze mob AI and movement, but let LivingEntity.tick() run.
     * This keeps hurtTime/timeUntilRegen advancing, so frozen mobs can
     * receive repeated hits instead of remaining permanently invulnerable.
     */
    @Inject(method = "tickMovement", at = @At("HEAD"), cancellable = true)
    private void sandevistan$freezeMobMovement(CallbackInfo ci) {
        MobEntity mob = (MobEntity) (Object) this;
        if (SandevistanMod.shouldFreeze(mob)) {
            mob.setVelocity(0.0, 0.0, 0.0);
            ci.cancel();
        }
    }
}
