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
    private static final ResourceLocation GROWTH = new ResourceLocation(Tags.MOD_ID, "textures/entity/spark_sheep_growth.png");

    public RenderSparkSheep(RenderManager rm) {
        super(rm, new ModelSheep2(), 0.7F);
        addLayer(new Wool());
        addLayer(new Growths());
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
            GlStateManager.color(0.28F + 0.57F * f, 0.20F + 0.35F * f, 0.36F + 0.64F * f);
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

    /** Наросты: по стадии обрастания. Кость обычным светом, гнойники светятся вместе с зарядом. */
    private class Growths implements LayerRenderer<EntitySparkSheep> {
        private final ModelSheepGrowths model = new ModelSheepGrowths();

        @Override
        public void doRenderLayer(EntitySparkSheep e, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                                  float netHeadYaw, float headPitch, float scale) {
            int st = e.stage();
            if (st <= 0 || e.isInvisible() || e.isChild()) {
                return;
            }
            net.minecraft.client.model.ModelRenderer h = ((net.minecraft.client.model.ModelQuadruped) getMainModel()).head;
            bindTexture(GROWTH);
            for (int i = 1; i <= st; i++) {
                model.head[i].rotationPointY = h.rotationPointY;
                model.head[i].rotateAngleX = h.rotateAngleX;
                model.head[i].rotateAngleY = h.rotateAngleY;
                model.body[i].render(scale);
                model.head[i].render(scale);
            }
            float f = Math.max(0.35F, e.fraction());
            int light = e.getBrightnessForRender();
            int sky = light / 65536, block = light % 65536;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(block, 240 * f), sky);
            for (int i = 2; i <= st; i++) {
                model.glow[i].render(scale);
            }
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
