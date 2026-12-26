package sunshine.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sunshine.SunshineClient;

// Replaces the panorama on every menu outside a world
@Mixin(Screen.class)
public class BackgroundMixin {
    @Shadow public int width;
    @Shadow public int height;

    @Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true)
    private void sunshine$background(DrawContext context, float delta, CallbackInfo info) {
        SunshineClient.background(context, width, height);
        info.cancel();
    }
}
