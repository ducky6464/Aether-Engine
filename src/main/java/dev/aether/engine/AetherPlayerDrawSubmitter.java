package dev.aether.engine;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.entity.player.SkinTextures;

/** Submits one contiguous draw call for one compatible player skin group. */
public final class AetherPlayerDrawSubmitter {
    private AetherPlayerDrawSubmitter() { }

    public static int submitSkinBatch(RenderPass pass, GpuBuffer vertexBuffer,
                                      AetherPlayerRenderQueue queue,
                                      AetherPlayerGeometryDrawPlan drawPlan,
                                      int skinGroup, GpuBufferSlice dynamicTransforms) {
        AetherRenderThread.assertCurrent();
        if (pass == null || vertexBuffer == null || queue == null || drawPlan == null
                || dynamicTransforms == null || skinGroup < 0 || skinGroup >= queue.skinGroupCount()) return 0;
        RenderPipeline pipeline = AetherPlayerPipeline.pipeline();
        if (pipeline == null) return 0;

        SkinTextures skin = queue.skinGroupTexture(skinGroup);
        pass.setPipeline(pipeline);
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms", dynamicTransforms);
        if (!AetherPlayerTextureBinder.bind(pass, skin)) return 0;
        LightmapTextureManager lightmap = MinecraftClient.getInstance().gameRenderer.getLightmapTextureManager();
        if (lightmap == null || lightmap.getGlTextureView() == null) return 0;
        pass.bindTexture("Sampler2", lightmap.getGlTextureView(),
                RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
        pass.setVertexBuffer(0, vertexBuffer);

        for (int batch = 0; batch < drawPlan.batchCount(); batch++) {
            if (drawPlan.batchSkinGroup(batch) != skinGroup) continue;
            int firstVertex = drawPlan.batchFirstVertex(batch);
            int vertexCount = drawPlan.batchVertexCount(batch);
            if (firstVertex < 0 || vertexCount <= 0) return 0;
            pass.draw(firstVertex, vertexCount);
            return 1;
        }
        return 0;
    }
}
