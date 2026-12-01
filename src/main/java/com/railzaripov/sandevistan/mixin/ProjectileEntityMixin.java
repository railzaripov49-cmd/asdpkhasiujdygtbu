package com.railzaripov.sandevistan.mixin;

import com.railzaripov.sandevistan.SandevistanMod;
import net.minecraft.entity.projectile.ProjectileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ProjectileEntity.class)
public abstract class ProjectileEntityMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void sandevistan$slowProjectile(CallbackInfo ci) {
        ProjectileEntity projectile = (ProjectileEntity) (Object) this;
        if (SandevistanMod.isActiveNear(projectile)) {
            projectile.setVelocity(projectile.getVelocity().multiply(0.20));
        }
    }
}
