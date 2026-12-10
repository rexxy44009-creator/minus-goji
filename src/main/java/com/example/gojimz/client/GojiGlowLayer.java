package com.example.gojimz.client;

import com.example.gojimz.GojiMZMod;
import com.example.gojimz.entity.GojiEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Second render pass of the Bedrock "dorsal_glow" render controller: only the dorsal plates that have
 * been reached by the current glow stage (plus back_jaw / glow_stuff before stage 20), drawn with the
 * glow texture and full brightness, additively.
 */
public class GojiGlowLayer extends GeoRenderLayer<GojiEntity> {
    private static final ResourceLocation GLOW =
            new ResourceLocation(GojiMZMod.MODID, "textures/entity/gojidraw_g_minus_zero_glow.png");

    public GojiGlowLayer(GeoRenderer<GojiEntity> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, GojiEntity animatable, BakedGeoModel bakedModel, RenderType renderType,
                       MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick,
                       int packedLight, int packedOverlay) {
        int stage = animatable.getGlowStage();
        Set<String> visible = new HashSet<>();
        for (int i = 0; i < GojiModel.DORSAL_BONES.length && i < stage; i++) {
            visible.add(GojiModel.DORSAL_BONES[i]);
        }
        if (stage < 20) {
            visible.add("back_jaw");
            visible.add("glow_stuff");
        }

        applyVisibility(bakedModel.getTopLevelBones(), visible);
        RenderType glowType = RenderType.eyes(GLOW);
        getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glowType,
                bufferSource.getBuffer(glowType), partialTick, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        showAll(bakedModel.getTopLevelBones());
    }

    /** Hide the bone itself (not its children) unless it is in the visible set. */
    private static void applyVisibility(List<GeoBone> bones, Set<String> visible) {
        for (GeoBone bone : bones) {
            bone.setHidden(!visible.contains(bone.getName()), false);
            applyVisibility(bone.getChildBones(), visible);
        }
    }

    private static void showAll(List<GeoBone> bones) {
        for (GeoBone bone : bones) {
            bone.setHidden(false, false);
            showAll(bone.getChildBones());
        }
    }
}
