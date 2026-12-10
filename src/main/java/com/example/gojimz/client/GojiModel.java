package com.example.gojimz.client;

import com.example.gojimz.GojiMZMod;
import com.example.gojimz.entity.GojiEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class GojiModel extends GeoModel<GojiEntity> {
    /** Bone that lights up at glow stage 1..20 (index 0 = stage 1), from the Bedrock render controller. */
    public static final String[] DORSAL_BONES = {
            "dorsal2", "fake_dorsal17", "fake_dorsal16", "fake_dorsal18", "fake_dorsal15", "fake_dorsal14",
            "fake_dorsal13", "dorsal18", "dorsal17", "fake_dorsal12", "fake_dorsal11", "fake_dorsal10",
            "fake_dorsal9", "fake_dorsal8", "fake_dorsal4", "dorsal12", "fake_dorsal5", "fake_dorsal",
            "dorsal_1", "dorsal_2"
    };

    private static final ResourceLocation MODEL =
            new ResourceLocation(GojiMZMod.MODID, "geo/gojidraw_g_minus_zero.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(GojiMZMod.MODID, "textures/entity/gojidraw_g_minus_zero.png");
    private static final ResourceLocation TEXTURE_BRUN =
            new ResourceLocation(GojiMZMod.MODID, "textures/entity/gojidraw_g_minus_zero_brun.png");
    private static final ResourceLocation ANIMATION =
            new ResourceLocation(GojiMZMod.MODID, "animations/gojidraw_g_minus_zero.animation.json");

    @Override
    public ResourceLocation getModelResource(GojiEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(GojiEntity animatable) {
        return animatable.isBrun() ? TEXTURE_BRUN : TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(GojiEntity animatable) {
        return ANIMATION;
    }

    /** Body pass of the Bedrock render controller: plates that already glow are hidden here. */
    @Override
    public void setCustomAnimations(GojiEntity animatable, long instanceId, AnimationState<GojiEntity> animationState) {
        int stage = animatable.getGlowStage();
        for (int i = 0; i < DORSAL_BONES.length; i++) {
            CoreGeoBone bone = getAnimationProcessor().getBone(DORSAL_BONES[i]);
            if (bone != null) {
                bone.setHidden(stage >= i + 1);
            }
        }
        for (String name : new String[] {"back_jaw", "glow_stuff"}) {
            CoreGeoBone bone = getAnimationProcessor().getBone(name);
            if (bone != null) {
                bone.setHidden(stage >= 20);
            }
        }
    }
}
