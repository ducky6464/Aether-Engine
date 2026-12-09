package dev.aether.engine.mixin;

import dev.aether.engine.AetherEntityVisibility;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies Aether's optional distance budget after vanilla frustum visibility succeeds. */
@Mixin(EntityRenderManager.class)
public abstract class EntityVisibilityMixin {
    @Inject(
            method = "shouldRender(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/Frustum;DDD)Z",
            at = @At("RETURN"),
            cancellable = true
    )
    private <E extends Entity> void aether$applyAdaptiveVisibility(
            E entity, Frustum frustum, double cameraX, double cameraY, double cameraZ,
            CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()
                && AetherEntityVisibility.shouldCull(entity, cameraX, cameraY, cameraZ)) {
            cir.setReturnValue(false);
        }
    }
}
