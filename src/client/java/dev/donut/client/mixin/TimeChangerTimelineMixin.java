package dev.donut.client.mixin;

import dev.donut.client.render.TimeChanger;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.LongSupplier;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.clock.ClockInstance;
import net.minecraft.world.clock.WorldClocks;

@Mixin(EnvironmentAttributeSystem.Builder.class)
abstract class TimeChangerTimelineMixin implements TimeChanger.TimelineClock {
    @Unique private LongSupplier donut$timelineClock;

    @Override
    public void donut$setTimelineClock(LongSupplier clock) {
        donut$timelineClock = clock;
    }

    @ModifyVariable(method = "addTimelineLayer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private ClockManager donut$useVisualClock(ClockManager original) {
        if (donut$timelineClock == null) return original;
        ClockInstance visual = new ClockInstance() {
            public long totalTicks() { return donut$timelineClock.getAsLong(); }
            public float partialTick() { return 0; }
            public float rate() { return 0; }
            public boolean isPaused() { return true; }
        };
        return clock -> clock.is(WorldClocks.OVERWORLD) ? visual : original.getInstance(clock);
    }
}
