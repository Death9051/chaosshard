package ru.death.chaosshard.core.client;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.util.ResourceLocation;
import ru.death.chaosshard.Tags;
import ru.death.chaosshard.core.EntitySparkSheep;

/**
 * Искрорун-тихоходка. С каждой стадией крупнее. По бокам переливается энергия: волна цвета бежит
 * от головы к хвосту (фиолетовый → розовый → бирюзовый), яркость растёт с зарядом, полный заряд мерцает.
 */
public class RenderSparkSheep extends RenderLiving<EntitySparkSheep> {

    private static final ResourceLocation SKIN = new ResourceLocation(Tags.MOD_ID, "textures/entity/spark_sheep.png");
    private static final float[][] HUES = {{0.66F, 0.32F, 1.0F}, {1.0F, 0.42F, 0.85F}, {0.35F, 0.95F, 1.0F}};

    public RenderSparkSheep(RenderManager rm) {
        super(rm, new ModelTardigrade(), 0.5F);
        addLayer(new Shimmer());
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySparkSheep e) {
        return SKIN;
    }

    @Override
    protected void preRenderCallback(EntitySparkSheep e, float partialTicks) {
        float s = e.scale() * (e.isChild() ? 0.5F : 1F);
        GlStateManager.scale(s, s, s);
        shadowSize = 0.5F * s;
    }

    private static float[] hue(float t) {
        t = t - (float) Math.floor(t);
        float x = t * 3F;
        int a = (int) x % 3, b = (a + 1) % 3;
        float k = x - (int) x;
        float[] p = HUES[a], q = HUES[b];
        return new float[]{p[0] + (q[0] - p[0]) * k, p[1] + (q[1] - p[1]) * k, p[2] + (q[2] - p[2]) * k};
    }

    private class Shimmer implements LayerRenderer<EntitySparkSheep> {
        @Override
        public void doRenderLayer(EntitySparkSheep e, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                                  float netHeadYaw, float headPitch, float scale) {
            if (e.isInvisible()) {
                return;
            }
            ModelTardigrade m = (ModelTardigrade) getMainModel();
            float f = e.fraction();
            float power = 0.25F + 0.75F * f;
            if (f >= 1F) {
                power = 0.8F + 0.2F * (float) Math.sin(ageInTicks * 0.9F);
            }
            int st = Math.max(0, Math.min(3, e.stage()));
            int light = e.getBrightnessForRender();
            int sky = light / 65536, block = light % 65536;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(block, 120 + 120 * power), sky);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            GlStateManager.depthMask(false);
            for (int i = 0; i < 4; i++) {
                float[] c = hue(ageInTicks * 0.012F - i * 0.12F + e.getEntityId() * 0.37F);
                // поверх волны цвета бежит волна яркости
                float wave = 0.6F + 0.4F * (float) Math.sin(ageInTicks * 0.18F - i * 1.1F);
                GlStateManager.color(c[0], c[1], c[2], power * wave);
                m.glow[st][i].render(scale);
            }
            GlStateManager.depthMask(true);
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableBlend();
            GlStateManager.color(1F, 1F, 1F, 1F);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
