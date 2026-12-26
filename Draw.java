package sunshine;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

public class Draw {
    public static void tex(DrawContext c, Identifier id, int x, int y, int w, int h,
                           float u, float v, int rw, int rh, int tw, int th) {
        c.drawTexture(id, x, y, w, h, u, v, rw, rh, tw, th);
    }
}
