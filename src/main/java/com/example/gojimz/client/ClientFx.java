package com.example.gojimz.client;

import com.example.gojimz.GojiMZMod;
import com.example.gojimz.GojiStats;
import com.example.gojimz.net.FxPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Camera shake, white flash and nuclear fog, driven by FxPacket. */
@Mod.EventBusSubscriber(modid = GojiMZMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientFx {
    private static long ticks;

    private static float shakeAmp;
    private static long shakeStart;
    private static long shakeEnd;

    private static long flashStart = -1000;
    private static int flashIn;
    private static int flashHold;
    private static int flashOut;

    private static boolean fog;
    private static long fogUntil;

    private ClientFx() {}

    public static void handle(int type, float f, int a, int b, int c) {
        switch (type) {
            case FxPacket.SHAKE -> {
                long remaining = shakeEnd - ticks;
                // keep the stronger shake if one is still running
                if (remaining <= 0 || f * a >= shakeAmp * remaining) {
                    shakeAmp = f;
                    shakeStart = ticks;
                    shakeEnd = ticks + Math.max(1, a);
                }
            }
            case FxPacket.FLASH -> {
                flashStart = ticks;
                flashIn = Math.max(1, a);
                flashHold = Math.max(0, b);
                flashOut = Math.max(1, c);
            }
            case FxPacket.FOG -> {
                fog = f > 0.5F;
                fogUntil = ticks + 20L * 120L;
            }
            default -> { }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ticks++;
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (ticks >= shakeEnd || shakeAmp <= 0.0F) {
            return;
        }
        float t = (float) (ticks - shakeStart) + (float) event.getPartialTick();
        float life = Math.max(1.0F, (float) (shakeEnd - shakeStart));
        float amp = shakeAmp * (1.0F - Mth.clamp(t / life, 0.0F, 1.0F)) * 3.0F;
        event.setYaw(event.getYaw() + Mth.sin(t * 1.7F) * amp);
        event.setPitch(event.getPitch() + Mth.sin(t * 2.3F + 1.0F) * amp);
        event.setRoll(event.getRoll() + Mth.sin(t * 3.1F + 2.0F) * amp * 0.5F);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        float t = (float) (ticks - flashStart) + event.getPartialTick();
        float total = flashIn + flashHold + flashOut;
        if (t < 0.0F || t > total) {
            return;
        }
        float alpha;
        if (t < flashIn) {
            alpha = t / flashIn;
        } else if (t < flashIn + flashHold) {
            alpha = 1.0F;
        } else {
            alpha = 1.0F - (t - flashIn - flashHold) / flashOut;
        }
        int a = (int) (Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F);
        if (a <= 0) {
            return;
        }
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        event.getGuiGraphics().fill(0, 0, w, h, (a << 24) | 0xFFFFFF);
    }

    private static boolean fogActive() {
        return fog && ticks < fogUntil;
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (!fogActive() || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        event.setNearPlaneDistance(0.0F);
        event.setFarPlaneDistance(GojiStats.FALLOUT_FOG_END);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!fogActive()) {
            return;
        }
        event.setRed(0x5A / 255.0F);
        event.setGreen(0x4E / 255.0F);
        event.setBlue(0x42 / 255.0F);
    }
}
