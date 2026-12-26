package sunshine.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sunshine.SunshineClient;

@Mixin(AbstractClientPlayerEntity.class)
public class CapeMixin {
    @Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true)
    private void sunshine$cape(CallbackInfoReturnable<SkinTextures> info) {
        if ((Object) this != MinecraftClient.getInstance().player || !SunshineClient.on("cape")) return;
        SkinTextures skin = info.getReturnValue();
        Identifier cape = SunshineClient.capeTexture();
        info.setReturnValue(new SkinTextures(skin.texture(), skin.textureUrl(), cape, cape, skin.model(), skin.secure()));
    }
}
