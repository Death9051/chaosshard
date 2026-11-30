package ru.death.chaosshard.core.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.MathHelper;
import ru.death.chaosshard.core.EntitySparkSheep;

/**
 * Искрорун в виде тихоходки: голова с хоботком-ртом, бочонок из четырёх складчатых сегментов,
 * четыре пары коротких лап с коготками (задняя пара смотрит назад). Сегменты чуть покачиваются при ходьбе.
 * Светящиеся полосы по бокам — отдельные части {@link #glow}, их рисует отрисовка своим цветом и на полной яркости;
 * чем выше стадия, тем шире полосы.
 */
public class ModelTardigrade extends ModelBase {

    public final ModelRenderer head, snout;
    public final ModelRenderer[] seg = new ModelRenderer[4];
    public final ModelRenderer[] legL = new ModelRenderer[4], legR = new ModelRenderer[4];
    /** [стадия][сегмент]: светящиеся полосы по бокам. */
    public final ModelRenderer[][] glow = new ModelRenderer[4][4];

    /** Сегменты: ширина, высота, длина и где по длине начинается (минус — к голове). */
    private static final int[][] SEG = {{8, 8, 4, -6}, {10, 9, 4, -2}, {9, 8, 4, 2}, {7, 6, 3, 6}};
    /** Низ тела (лапы короткие, 3 пикселя). */
    private static final float BOTTOM = 21F;

    public ModelTardigrade() {
        textureWidth = 64;
        textureHeight = 64;
        head = new ModelRenderer(this, 0, 0);
        head.addBox(-3F, -2.5F, -4F, 6, 5, 4);
        head.setRotationPoint(0F, BOTTOM - 4.5F, -6F);
        snout = new ModelRenderer(this, 20, 0);
        snout.addBox(-1.5F, -1.5F, -2F, 3, 3, 2);
        snout.setRotationPoint(0F, 0.5F, -4F);
        head.addChild(snout);
        int v = 10;
        for (int i = 0; i < 4; i++) {
            int[] d = SEG[i];
            seg[i] = new ModelRenderer(this, 0, v);
            seg[i].addBox(-d[0] / 2F, -d[1], 0F, d[0], d[1], d[2]);
            seg[i].setRotationPoint(0F, BOTTOM, d[3]);
            v += d[1] + d[2] + 1;
        }
        float[] legZ = {-4.5F, -0.5F, 3.5F, 7F};
        for (int i = 0; i < 4; i++) {
            legL[i] = leg(legZ[i], 3.2F, i);
            legR[i] = leg(legZ[i], -3.2F, i);
        }
        for (int st = 0; st < 4; st++) {
            int h = 2 + st;               // полоса шире с каждой стадией
            for (int i = 0; i < 4; i++) {
                int[] d = SEG[i];
                int hh = Math.min(h, d[1] - 2);
                glow[st][i] = new ModelRenderer(this, 40, 0);
                glow[st][i].addBox(d[0] / 2F - 0.3F, -d[1] / 2F - hh / 2F - 1F, 0.5F, 1, hh, d[2] - 1);
                glow[st][i].addBox(-d[0] / 2F - 0.7F, -d[1] / 2F - hh / 2F - 1F, 0.5F, 1, hh, d[2] - 1);
                if (st >= 2) {
                    // на поздних стадиях свет выходит и на спину пятнами
                    glow[st][i].addBox(-1F, -d[1] - 0.4F, 1F, 2, 1, Math.max(1, d[2] - 2));
                }
                glow[st][i].setRotationPoint(0F, BOTTOM, d[3]);
            }
        }
    }

    private ModelRenderer leg(float z, float x, int i) {
        ModelRenderer r = new ModelRenderer(this, 40, 16 + i * 6);
        r.addBox(-1.5F, 0F, -1.5F, 3, 3, 3);
        ModelRenderer claw = new ModelRenderer(this, 52, 16);
        claw.addBox(-1.5F, 2.2F, i == 3 ? 1.2F : -2.2F, 3, 1, 1);
        r.addChild(claw);
        r.setRotationPoint(x, BOTTOM, z);
        if (i == 3) {
            r.rotateAngleX = 0.6F;   // задняя пара смотрит назад
        }
        return r;
    }

    @Override
    public void setLivingAnimations(EntityLivingBase e, float limbSwing, float limbSwingAmount, float partialTicks) {
        float eat = e instanceof EntitySparkSheep ? ((EntitySparkSheep) e).getHeadRotationPointY(partialTicks) : 0F;
        head.rotationPointY = BOTTOM - 4.5F + eat * 3F;
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch,
                                  float scale, Entity e) {
        head.rotateAngleY = netHeadYaw * 0.017453292F * 0.6F;
        head.rotateAngleX = headPitch * 0.017453292F * 0.5F;
        for (int i = 0; i < 4; i++) {
            // лапы перебирают волной от головы к хвосту, левые и правые вразнобой
            float ph = limbSwing * 0.9F - i * 1.2F;
            float base = i == 3 ? 0.6F : 0F;
            legL[i].rotateAngleX = base + MathHelper.cos(ph) * 0.9F * limbSwingAmount;
            legR[i].rotateAngleX = base + MathHelper.cos(ph + (float) Math.PI) * 0.9F * limbSwingAmount;
            // бочонок мягко переваливается
            float roll = MathHelper.cos(limbSwing * 0.45F - i * 0.7F) * 0.08F * limbSwingAmount
                    + MathHelper.sin(ageInTicks * 0.05F - i * 0.5F) * 0.02F;
            seg[i].rotateAngleZ = roll;
            for (int st = 0; st < 4; st++) {
                glow[st][i].rotateAngleZ = roll;
            }
        }
    }

    @Override
    public void render(Entity e, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, e);
        head.render(scale);
        for (int i = 0; i < 4; i++) {
            seg[i].render(scale);
            legL[i].render(scale);
            legR[i].render(scale);
        }
    }
}
