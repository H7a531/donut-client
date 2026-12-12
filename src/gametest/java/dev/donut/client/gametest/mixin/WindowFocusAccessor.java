package dev.donut.client.gametest.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Window.class)
public interface WindowFocusAccessor {
    @Invoker("onFocus") void donut$focus(boolean focused);
}
