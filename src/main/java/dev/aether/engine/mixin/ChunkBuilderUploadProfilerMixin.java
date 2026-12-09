package dev.aether.engine.mixin;

import dev.aether.engine.AetherChunkUploadProfiler;
import dev.aether.engine.AetherChunkUploadScheduler;
import net.minecraft.client.render.chunk.ChunkBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Times vanilla chunk uploads and optionally defers extra drains under frame pressure. */
@Mixin(ChunkBuilder.class)
public abstract class ChunkBuilderUploadProfilerMixin {
    @Inject(method = "upload()V", at = @At("HEAD"), cancellable = true)
    private void aether$gateAndBeginChunkUpload(CallbackInfo ci) {
        if (AetherChunkUploadScheduler.shouldDeferUpload()) {
            ci.cancel();
            return;
        }
        AetherChunkUploadProfiler.beginUpload();
    }

    @Inject(method = "upload()V", at = @At("RETURN"))
    private void aether$endChunkUploadProfile(CallbackInfo ci) {
        AetherChunkUploadProfiler.endUpload();
    }
}
