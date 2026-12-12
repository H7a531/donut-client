package dev.donut.client.fullbright;

import dev.donut.client.config.ClientConfig;

/** Overrides only the lightmap's gamma, leaving the saved brightness option intact. */
public final class FullbrightController implements AutoCloseable {
    public static final double GAMMA = 1000.0;

    private static FullbrightController instance;
    private final ClientConfig config;
    private boolean closed;

    public FullbrightController(ClientConfig config) {
        this.config = config;
        instance = this;
    }

    public static FullbrightController getInstance() { return instance; }

    public boolean isActive() { return !closed && config.fullbright.enabled; }

    public static double effectiveGamma(double originalGamma) {
        return instance != null && instance.isActive() ? GAMMA : originalGamma;
    }

    @Override
    public void close() {
        closed = true;
    }
}
