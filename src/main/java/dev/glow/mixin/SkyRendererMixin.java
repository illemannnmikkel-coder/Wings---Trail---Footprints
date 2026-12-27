package dev.glow.mixin;

import dev.glow.Glow;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
    // require = 0: if the method differs, the sky stays normal instead of crashing the game
    @ModifyVariable(method = "renderSkyDisc", at = @At("HEAD"), argsOnly = true, require = 0)
    private int glow$skyColour(int original) {
        if (Glow.config == null || Glow.config.skyColour < 0) return original;
        int rgb = Glow.config.rgb(Glow.config.skyColour, 0x3B2A8C, Glow.config.skyHex);
        return (original & 0xFF000000) | rgb;
    }
}
