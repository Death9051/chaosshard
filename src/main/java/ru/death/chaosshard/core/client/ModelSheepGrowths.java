package ru.death.chaosshard.core.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

/**
 * Наросты Искроруна по стадиям. Части на теле повторяют поворот тела овцы (лёжа на боку, +90° по X):
 * в их системе x — поперёк, y — вдоль (минус к голове), z — вверх (спина около 0.75 вместе с руном).
 * Части на голове повторяют поворот головы. Светящиеся гнойники — отдельно, их рисуют на полной яркости.
 */
public class ModelSheepGrowths extends ModelBase {

    /** [стадия 1..3]: кость на теле, свечение на теле, кость на голове. */
    public final ModelRenderer[] body = new ModelRenderer[4], glow = new ModelRenderer[4], head = new ModelRenderer[4];

    public ModelSheepGrowths() {
        textureWidth = 32;
        textureHeight = 32;
        for (int i = 1; i <= 3; i++) {
            body[i] = part(0, 0, 0, 5, 2, (float) (Math.PI / 2));
            glow[i] = part(0, 16, 0, 5, 2, (float) (Math.PI / 2));
            head[i] = part(0, 0, 0, 6, -8, 0);
        }
        // 1: по хребту пробиваются костяные шипы, один на загривке
        spike(body[1], -8.5F, 0.4F, 3);
        spike(body[1], -4.5F, 0.4F, 4);
        spike(body[1], -0.5F, 0.4F, 3);
        spike(body[1], 3.5F, 0.4F, 2);
        // 2: шипы по бокам, на боках и спине набухают светящиеся гнойники
        for (float y : new float[]{-6.5F, -1.5F, 3F}) {
            body[2].addBox(5.2F, y, -3.5F, 3, 2, 2);
            body[2].addBox(-8.2F, y, -3.5F, 3, 2, 2);
        }
        for (float y : new float[]{-4F, 1.5F}) {
            glow[2].addBox(4.6F, y, -6.5F, 3, 3, 3);
            glow[2].addBox(-7.6F, y, -6.5F, 3, 3, 3);
        }
        glow[2].addBox(1.8F, -2.5F, 0.2F, 3, 3, 2);
        glow[2].addBox(-4.8F, 2F, 0.2F, 3, 3, 2);
        // 3: спину закрывают костяные пластины с высоким гребнем, на хвосте шипы, на голове рога
        for (float y : new float[]{-9F, -5.5F, -2F, 1.5F, 4.5F}) {
            body[3].addBox(-4F, y, 0.5F, 8, 3, 1);
        }
        spike(body[3], -7F, 1.5F, 5);
        spike(body[3], -3.5F, 1.5F, 6);
        spike(body[3], 0F, 1.5F, 5);
        spike(body[3], 3F, 1.5F, 4);
        body[3].addBox(-1F, 6.5F, -3F, 2, 3, 2);
        body[3].addBox(-1F, 8.5F, -1.5F, 2, 2, 2);
        for (float y : new float[]{-3F, 3.5F}) {
            body[3].addBox(5.2F, y, -6.5F, 4, 1, 1);
            body[3].addBox(-9.2F, y, -6.5F, 4, 1, 1);
        }
        for (float y : new float[]{-8.5F, 5F}) {
            glow[3].addBox(4.4F, y, -5F, 3, 3, 3);
            glow[3].addBox(-7.4F, y, -5F, 3, 3, 3);
        }
        for (int side : new int[]{-1, 1}) {
            float a = side < 0 ? -5F : 3F, b = side < 0 ? -6.5F : 4.5F;
            head[3].addBox(a, -6.5F, -3F, 2, 3, 2);     // вверх из лба
            head[3].addBox(b, -8F, -1.5F, 2, 2, 3);      // назад
            head[3].addBox(b, -6.5F, 1.5F, 2, 3, 2);     // вниз за ухом
            head[3].addBox(b, -4F, 0F, 2, 2, 2);         // завиток вперёд
        }
    }

    private ModelRenderer part(int u, int v, float x, float y, float z, float rotX) {
        ModelRenderer r = new ModelRenderer(this, u, v);
        r.setRotationPoint(x, y, z);
        r.rotateAngleX = rotX;
        return r;
    }

    /** Шип по хребту: основание 2x2 от высоты z, высота h, в точке y вдоль тела. */
    private static void spike(ModelRenderer r, float y, float z, int h) {
        r.addBox(-1F, y, z, 2, 2, h);
    }
}
