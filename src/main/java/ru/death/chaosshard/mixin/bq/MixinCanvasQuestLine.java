package ru.death.chaosshard.mixin.bq;

import betterquesting.api2.client.gui.controls.PanelButtonQuest;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.panels.lists.CanvasQuestLine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * «Вписать в экран» в книге квестов подбирает масштаб по видимым квестам, а смотрит в середину всего холста,
 * то есть в центр фона главы. Квесты, которые видны игроку, могут лежать в стороне от него, и глава открывалась
 * с квестами у края или за ним. Здесь взгляд переводится на середину видимых квестов.
 */
@Mixin(value = CanvasQuestLine.class, remap = false)
public abstract class MixinCanvasQuestLine {

    @Inject(method = "fitToWindow", at = @At("TAIL"), remap = false, require = 0)
    private void chaosshard$centerOnQuests(CallbackInfo ci) {
        CanvasQuestLine self = (CanvasQuestLine) (Object) this;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (PanelButtonQuest b : self.getQuestButtons()) {
            IGuiRect r = b.rect;
            minX = Math.min(minX, r.getX());
            minY = Math.min(minY, r.getY());
            maxX = Math.max(maxX, r.getX() + r.getWidth());
            maxY = Math.max(maxY, r.getY() + r.getHeight());
        }
        float zoom = self.getZoom();
        if (minX > maxX || zoom <= 0F) {
            return;
        }
        int viewW = (int) Math.ceil(self.getTransform().getWidth() / zoom);
        int viewH = (int) Math.ceil(self.getTransform().getHeight() / zoom);
        self.setScrollX((minX + maxX) / 2 - viewW / 2);
        self.setScrollY((minY + maxY) / 2 - viewH / 2);
    }
}
