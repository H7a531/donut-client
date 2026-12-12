package dev.donut.client.mixin;

import dev.donut.client.freecam.FreecamController;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class LevelRendererMixin {
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void donut$freecamTerrain(CameraRenderState state, DeltaTracker delta, CallbackInfo ci) {
        if (FreecamController.enabled()) state.smartCull = false;
    }
}
