package dev.donut.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftPickAccessor {
    @Invoker("pick") void donut$pick(float partialTick);
}
