package dev.aether.engine.mixin;

import dev.aether.engine.AetherEntityRenderProfiler;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Measures CPU extraction and render-command enqueue separately. */
@Mixin(EntityRenderManager.class)
public abstract class EntityRenderManagerProfilerMixin {
    @Inject(
            method = "getAndUpdateRenderState(Lnet/minecraft/entity/Entity;F)Lnet/minecraft/client/render/entity/state/EntityRenderState;",
            at = @At("HEAD")
    )
    private <E extends Entity> void aether$beginEntityExtraction(
            E entity, float tickProgress, CallbackInfoReturnable<EntityRenderState> cir) {
        AetherEntityRenderProfiler.beginExtraction(entity);
    }

    @Inject(
            method = "getAndUpdateRenderState(Lnet/minecraft/entity/Entity;F)Lnet/minecraft/client/render/entity/state/EntityRenderState;",
            at = @At("RETURN")
    )
    private <E extends Entity> void aether$endEntityExtraction(
            E entity, float tickProgress, CallbackInfoReturnable<EntityRenderState> cir) {
        AetherEntityRenderProfiler.endExtraction();
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/EntityRenderState;Lnet/minecraft/client/render/state/CameraRenderState;DDDLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;)V",
            at = @At("HEAD")
    )
    private void aether$beginEntityRenderEnqueue(
            EntityRenderState state, CameraRenderState cameraState,
            double offsetX, double offsetY, double offsetZ,
            MatrixStack matrices, OrderedRenderCommandQueue queue, CallbackInfo ci) {
        AetherEntityRenderProfiler.beginRenderEnqueue();
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/EntityRenderState;Lnet/minecraft/client/render/state/CameraRenderState;DDDLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;)V",
            at = @At("RETURN")
    )
    private void aether$endEntityRenderEnqueue(
            EntityRenderState state, CameraRenderState cameraState,
            double offsetX, double offsetY, double offsetZ,
            MatrixStack matrices, OrderedRenderCommandQueue queue, CallbackInfo ci) {
        AetherEntityRenderProfiler.endRenderEnqueue();
    }
}
