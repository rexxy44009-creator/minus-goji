package com.example.gojimz.particle;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** One render type per material + texture: additive, alpha blended or alpha-tested billboards. */
public final class BedrockRenderTypes {
    private static final Map<String, ParticleRenderType> CACHE = new HashMap<>();

    private BedrockRenderTypes() {}

    public static ParticleRenderType of(String material, ResourceLocation texture) {
        String key = material + "|" + texture;
        ParticleRenderType type = CACHE.get(key);
        if (type == null) {
            final boolean additive = material.equals("particles_add");
            final boolean depth = material.equals("particles_alpha");
            type = new ParticleRenderType() {
                @Override
                public void begin(BufferBuilder builder, TextureManager textures) {
                    RenderSystem.depthMask(depth);
                    RenderSystem.setShaderTexture(0, texture);
                    RenderSystem.enableBlend();
                    if (additive) {
                        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
                    } else {
                        RenderSystem.defaultBlendFunc();
                    }
                    builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
                }

                @Override
                public void end(Tesselator tesselator) {
                    tesselator.end();
                    RenderSystem.depthMask(true);
                    RenderSystem.defaultBlendFunc();
                }

                @Override
                public String toString() {
                    return "gojimz:" + key;
                }
            };
            CACHE.put(key, type);
        }
        return type;
    }
}
