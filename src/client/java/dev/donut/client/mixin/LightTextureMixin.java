package dev.donut.client.mixin;

import dev.donut.client.fullbright.FullbrightController;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(LightmapRenderStateExtractor.class)
abstract class LightTextureMixin {
    @Shadow private boolean needsUpdate;
    @Unique private boolean donut$lastFullbright;

    @Inject(method = "extract", at = @At("HEAD"))
    private void donut$refreshAfterToggle(CallbackInfo ci) {
        var controller = FullbrightController.getInstance();
        boolean active = controller != null && controller.isActive();
        if (active != donut$lastFullbright) needsUpdate = true;
        donut$lastFullbright = active;
    }

    @Redirect(method = "extract", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;", ordinal = 0),
            slice = @Slice(from = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/Options;gamma()Lnet/minecraft/client/OptionInstance;")))
    private Object donut$fullbrightGamma(OptionInstance<Double> gamma) {
        return FullbrightController.effectiveGamma(gamma.get());
    }
}
