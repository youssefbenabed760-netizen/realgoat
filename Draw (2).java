package sunshine;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.RenderLayer;

public class Draw {
    public static void tex(DrawContext c, Identifier id, int x, int y, int w, int h,
                           float u, float v, int rw, int rh, int tw, int th) {
        c.drawTexture(RenderLayer::getGuiTextured, id, x, y, u, v, w, h, rw, rh, tw, th);
    }
}
