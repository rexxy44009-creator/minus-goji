package com.example.gojimz.client;

import com.example.gojimz.entity.GojiEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public class GojiGlowLayer extends GeoRenderLayer<GojiEntity> {
    private static final ResourceLocation GLOW_TEXTURE =
            new ResourceLocation("gojidraw_mz", "textures/entity/gojidraw_g_minus_zero_glow.png");

    public GojiGlowLayer(GeoRenderer<GojiEntity> entityRenderer) {
        super(entityRenderer);
    }

    @Override
    public void render(
            PoseStack poseStack,
            GojiEntity animatable,
            BakedGeoModel bakedModel,
            RenderType renderType,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        if (bakedModel == null || !shouldRenderGlow(animatable)) {
            return;
        }

        Set<String> visible = getVisibleGlowBones(animatable);
        RenderType glowType = RenderType.eyes(GLOW_TEXTURE);
        VertexConsumer glowConsumer = bufferSource.getBuffer(glowType);

        applyVisibility(bakedModel.topLevelBones(), visible);
        getRenderer().reRender(
                bakedModel,
                poseStack,
                bufferSource,
                animatable,
                glowType,
                glowConsumer,
                partialTick,
                15728880,
                OverlayTexture.NO_OVERLAY,
                1.0F,
                1.0F,
                1.0F,
                1.0F
        );
        showAll(bakedModel.topLevelBones());
    }

    protected boolean shouldRenderGlow(GojiEntity entity) {
        return true;
    }

    protected Set<String> getVisibleGlowBones(GojiEntity entity) {
        return Collections.emptySet();
    }

    private void applyVisibility(List<GeoBone> bones, Set<String> visible) {
        for (GeoBone bone : bones) {
            bone.setHidden(!visible.contains(bone.getName()));
            applyVisibility(bone.getChildBones(), visible);
        }
    }

    private void showAll(List<GeoBone> bones) {
        for (GeoBone bone : bones) {
            bone.setHidden(false);
            showAll(bone.getChildBones());
        }
    }
}
