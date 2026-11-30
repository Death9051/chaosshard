package ru.death.chaosshard.core.client;

import net.minecraft.client.model.ModelSheep1;
import net.minecraft.client.model.ModelSheep2;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.util.ResourceLocation;
import ru.death.chaosshard.Tags;
import ru.death.chaosshard.core.EntitySparkSheep;

/** Искрорун: тёмная овца, руно светится тем ярче, чем больше в нём заряда; полный заряд мерцает. */
public class RenderSparkSheep extends RenderLiving<EntitySparkSheep> {

    private static final ResourceLocation SKIN = new ResourceLocation(Tags.MOD_ID, "textures/entity/spark_sheep.png");
    private static final ResourceLocation FUR = new ResourceLocation(Tags.MOD_ID, "textures/entity/spark_sheep_fur.png");

    public RenderSparkSheep(RenderManager rm) {
        super(rm, new ModelSheep2(), 0.7F);
        addLayer(new Wool());
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySparkSheep e) {
        return SKIN;
    }

    private class Wool implements LayerRenderer<EntitySparkSheep> {
        private final ModelSheep1 model = new ModelSheep1();

        @Override
        public void doRenderLayer(EntitySparkSheep e, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                                  float netHeadYaw, float headPitch, float scale) {
            if (e.getSheared() || e.isInvisible()) {
                return;
            }
            float f = e.fraction();
            if (f >= 1F) {
                f = 0.85F + 0.15F * (float) Math.sin(ageInTicks * 0.8F);
            }
            bindTexture(FUR);
            GlStateManager.color(0.45F + 0.55F * f, 0.35F + 0.55F * f, 0.55F + 0.45F * f);
            int light = e.getBrightnessForRender();
            int sky = light / 65536, block = light % 65536;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(block, 240 * f), sky);
            model.setModelAttributes(getMainModel());
            model.setLivingAnimations(e, limbSwing, limbSwingAmount, partialTicks);
            model.render(e, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
            GlStateManager.color(1F, 1F, 1F);
        }

        @Override
        public boolean shouldCombineTextures() {
            return true;
        }
    }
}
