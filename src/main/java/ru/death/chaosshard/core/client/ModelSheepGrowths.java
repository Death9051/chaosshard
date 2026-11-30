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
        // 1: по хребту пробиваются три коротких шипа
        spike(body[1], -6, 2);
        spike(body[1], -2, 3);
        spike(body[1], 2, 2);
        // 2: гребень длиннее, шипы по бокам, на боках набухают светящиеся гнойники
        spike(body[2], -8, 2);
        spike(body[2], 4, 3);
        for (int y : new int[]{-5, 1}) {
            body[2].addBox(5.4F, y, -3F, 2, 1, 1);
            body[2].addBox(-7.4F, y, -3F, 2, 1, 1);
        }
        for (int y : new int[]{-3, 3}) {
            glow[2].addBox(4.8F, y, -5.5F, 2, 2, 2);
            glow[2].addBox(-6.8F, y, -5.5F, 2, 2, 2);
        }
        glow[2].addBox(-1F, -9F, -1F, 2, 2, 2);
        // 3: высокий гребень, шипы на хвосте, на голове закрученные рога, по бокам ещё гнойники
        spike(body[3], -4, 5);
        spike(body[3], 0, 4);
        body[3].addBox(-0.5F, 6.5F, -2.5F, 1, 3, 1);
        body[3].addBox(-0.5F, 8.5F, -1.5F, 1, 1, 2);
        for (int y : new int[]{-8, -2, 4}) {
            body[3].addBox(5.4F, y, -5F, 3, 1, 1);
            body[3].addBox(-8.4F, y, -5F, 3, 1, 1);
        }
        for (int y : new int[]{-7, 0}) {
            glow[3].addBox(4.6F, y, -3F, 2, 2, 2);
            glow[3].addBox(-6.6F, y, -3F, 2, 2, 2);
        }
        for (int side : new int[]{-1, 1}) {
            float x0 = side < 0 ? -4.6F : 3.6F, x1 = side < 0 ? -5.6F : 4.6F;
            head[3].addBox(x0, -6.2F, -3F, 1, 2, 1);    // вверх
            head[3].addBox(x1, -7.2F, -2.5F, 1, 1, 2);  // назад
            head[3].addBox(x1, -6.2F, -0.5F, 1, 2, 1);  // вниз
            head[3].addBox(x1, -4.2F, -1.5F, 1, 1, 1);  // завиток вперёд
        }
    }

    private ModelRenderer part(int u, int v, float x, float y, float z, float rotX) {
        ModelRenderer r = new ModelRenderer(this, u, v);
        r.setRotationPoint(x, y, z);
        r.rotateAngleX = rotX;
        return r;
    }

    /** Шип по хребту высотой h в точке y вдоль тела. */
    private static void spike(ModelRenderer r, float y, int h) {
        r.addBox(-0.5F, y, 0.4F, 1, 1, h);
    }
}
