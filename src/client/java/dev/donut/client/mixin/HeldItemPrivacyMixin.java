package dev.donut.client.mixin;

import dev.donut.client.hotbar.HotbarBlur;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItems.class)
abstract class HeldItemPrivacyMixin {
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void donut$hideItems(LocalPlayer player, float partialTick,
                                 FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
        if (!HotbarBlur.hideHeldItems()) return;
        state.mainHandItem = ItemStack.EMPTY;
        state.offHandItem = ItemStack.EMPTY;
        state.mainHandRenderState.clear();
        state.offHandRenderState.clear();
        state.hasMainHandMapData = false;
        state.hasOffHandMapData = false;
        state.isScoping = false;
        state.handRenderSelection = FirstPersonHandsAndItemsRenderState.HandRenderSelection.RENDER_MAIN_HAND_ONLY;
    }
}
