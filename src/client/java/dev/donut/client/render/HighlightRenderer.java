package dev.donut.client.render;

import dev.donut.client.config.ClientConfig;
import dev.donut.client.chunkfinder.ChunkFinderScanner;
import dev.donut.client.amethyst.AmethystScanner;
import dev.donut.client.blockesp.BlockEspController;
import dev.donut.client.blockesp.OreMarker;
import dev.donut.client.gui.BaseFinderPanel;
import dev.donut.client.autobuild.MaterialTracker;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.SimpleGizmoCollector;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/** Batches finder overlays using the 26.3 render pipeline and render-state APIs. */
public final class HighlightRenderer implements AutoCloseable {
    private final ClientConfig config;
    private final ChunkFinderScanner chunkScanner;
    private final AmethystScanner amethystScanner;
    private final dev.donut.client.light.LightDebugScanner lightDebug;
    private final BlockEspController blockEsp;
    private final SchematicGhosts ghosts = new SchematicGhosts();
    private boolean registered;
    private boolean closed;

    public HighlightRenderer(ClientConfig config) {
        this(config, null);
    }

    public HighlightRenderer(ClientConfig config, ChunkFinderScanner chunkScanner) {
        this(config, chunkScanner, null);
    }

    public HighlightRenderer(ClientConfig config, ChunkFinderScanner chunkScanner, AmethystScanner amethystScanner) {
        this(config, chunkScanner, amethystScanner, null);
    }

    public HighlightRenderer(ClientConfig config, ChunkFinderScanner chunkScanner, AmethystScanner amethystScanner, dev.donut.client.light.LightDebugScanner lightDebug) {
        this(config, chunkScanner, amethystScanner, lightDebug, null);
    }

    public HighlightRenderer(ClientConfig config, ChunkFinderScanner chunkScanner, AmethystScanner amethystScanner,
                             dev.donut.client.light.LightDebugScanner lightDebug, BlockEspController blockEsp) {
        this.lightDebug = lightDebug;
        this.blockEsp = blockEsp;
        this.config = config;
        this.chunkScanner = chunkScanner;
        this.amethystScanner = amethystScanner;
    }

    public void register() {
        if (registered) return;
        registered = true;
        LevelExtractionEvents.END_EXTRACTION.register(this::extract);
    }

    private void extract(LevelExtractionContext context) {
        if (closed) return;
        Vec3 camera = context.camera().position();
        if (chunkScanner != null && config.chunkFinder.enabled) BaseFinderPanel.captureProjection(context);
        List<DrawBox> boxes = new ArrayList<>();
        List<DrawLine> lines = new ArrayList<>();
        if (chunkScanner != null && config.chunkFinder.enabled && config.chunkFinder.alpha > 0) {
            var settings = config.chunkFinder;
            for (var marker : chunkScanner.snapshot()) {
                if (marker.bounds().distanceToSqr(camera) > settings.objectRange * settings.objectRange) continue;
                int color = (settings.alpha << 24) | (settings.categoryColor(marker.category()) & 0xFFFFFF);
                for (var shape : marker.shapes()) {
                    AABB bounds = shape.inflate(.008);
                    if (!context.camera().getCullFrustum().isVisible(bounds)) continue;
                    boxes.add(new DrawBox(bounds.move(-camera.x, -camera.y, -camera.z), 0, color, 1.8f, true));
                }
            }
        }
        if (amethystScanner != null && config.amethyst.enabled) {
            var forward = context.camera().forwardVector();
            Vec3 start = new Vec3(forward.x(), forward.y(), forward.z()).scale(.1);
            for (var pos : amethystScanner.snapshot()) {
                if (!context.level().hasChunkAt(pos)) continue;
                AABB bounds = new AABB(pos);
                if (context.camera().getCullFrustum().isVisible(bounds)) boxes.add(new DrawBox(bounds.move(-camera.x,-camera.y,-camera.z),
                        AmethystScanner.COLOR, AmethystScanner.COLOR, 1.5f, true));
                if (config.amethyst.tracer) lines.add(new DrawLine(start, Vec3.atCenterOf(pos).subtract(camera), AmethystScanner.COLOR));
            }
        }
        if (lightDebug != null && config.lightDebug.enabled) {
            for (var entry : lightDebug.snapshot().entrySet()) {
                int fill = dev.donut.client.light.LightDebugScanner.fillColor(config.lightDebug.color, entry.getKey());
                int stroke = dev.donut.client.light.LightDebugScanner.strokeColor(fill);
                for (AABB bounds : entry.getValue()) {
                    if (!context.level().getChunkSource().hasChunk((int)bounds.minX >> 4, (int)bounds.minZ >> 4) || !context.camera().getCullFrustum().isVisible(bounds)) continue;
                    boxes.add(new DrawBox(bounds.move(-camera.x,-camera.y,-camera.z), fill, stroke, 1.5f, true));
                }
            }
        }
        if (blockEsp != null && config.blockEsp.enabled && config.blockEsp.opacity > 0
                && context.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) {
            var settings = config.blockEsp;
            for (var marker : blockEsp.snapshot()) {
                int rgb = marker.kind() == OreMarker.Kind.EMERALD ? settings.emeraldColor : settings.coalColor;
                int outline = settings.opacity << 24 | rgb;
                AABB bounds = new AABB(marker.pos()).inflate(.003);
                if (context.camera().getCullFrustum().isVisible(bounds)) boxes.add(new DrawBox(bounds.move(-camera.x, -camera.y, -camera.z),
                        argb(rgb, settings.opacity / 255.0 * .12), outline, 1.8f, true));
                if (settings.tracers) lines.add(new DrawLine(Vec3.ZERO, Vec3.atCenterOf(marker.pos()).subtract(camera), outline, true));
            }
        }
        if (config.playerEsp.enabled && config.playerEsp.opacity > 0) addPlayerOutlines(context, camera, boxes);
        var soundDetector = dev.donut.client.sound.SoundDetectorController.get();
        if (soundDetector != null) for (var incident : soundDetector.markers()) {
            AABB bounds = new AABB(incident.x() - .3, incident.y(), incident.z() - .3,
                    incident.x() + .3, incident.y() + .6, incident.z() + .3);
            if (!context.camera().getCullFrustum().isVisible(bounds)) continue;
            int color = incident.priority() == dev.donut.client.sound.SoundIncident.Priority.CRITICAL
                    ? config.soundDetector.criticalColor : config.soundDetector.warningColor;
            boxes.add(new DrawBox(bounds.move(-camera.x, -camera.y, -camera.z),
                    argb(color, .12), argb(color, .85), 1.5f, true));
        }
        for (SchematicGhosts.Ghost ghost : ghosts.nearby(camera)) {
            boolean loaded = MaterialTracker.isLoaded(context.level(), ghost.pos());
            var actual = loaded ? context.level().getBlockState(ghost.pos()) : null;
            if (actual != null && actual.equals(ghost.state())) continue;
            boolean conflict = actual != null && !actual.canBeReplaced() && !actual.is(ghost.state().getBlock());
            int color = !loaded ? 0xB788FF : conflict ? 0xFF657B : ghost.state().getMapColor(context.level(), ghost.pos()).col;
            if (color == 0) color = config.accentColor;
            VoxelShape shape = ghost.state().getShape(context.level(), ghost.pos());
            AABB bounds = (shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds())
                    .move(ghost.pos()).inflate(.002);
            if (!context.camera().getCullFrustum().isVisible(bounds)) continue;
            boxes.add(new DrawBox(bounds.move(-camera.x, -camera.y, -camera.z),
                    argb(color, config.autoBuilder.previewOpacity), argb(color, .8), 1.3f, false));
        }
        if (boxes.isEmpty() && lines.isEmpty()) return;
        var collector = new SimpleGizmoCollector();
        try (var ignored = Gizmos.withCollector(collector)) {
            for (DrawBox box : boxes) {
                var gizmo = Gizmos.cuboid(box.bounds.move(camera), new GizmoStyle(box.outline, box.width, box.fill));
                if (box.throughWalls) gizmo.setAlwaysOnTop();
            }
            var forward = context.camera().forwardVector();
            Vec3 crosshair = new Vec3(forward.x(), forward.y(), forward.z());
            for (DrawLine line : lines) {
                Vec3 from = camera.add(line.crosshair ? crosshair : line.from);
                Gizmos.line(from, camera.add(line.to), line.color, 1.5f).setAlwaysOnTop();
            }
        }
        context.levelRenderer().addMainThreadGizmos(collector.drainGizmos());
    }

    private void addPlayerOutlines(LevelExtractionContext context, Vec3 camera, List<DrawBox> boxes) {
        var viewer = Minecraft.getInstance().player;
        if (viewer == null) return;

        var settings = config.playerEsp;
        int outline = settings.opacity << 24 | settings.color;
        double rangeSquared = (double) settings.range * settings.range;
        var world = context.level();
        var cameraEntity = context.camera().entity();
        for (var player : world.players()) {
            if (player == viewer || player == cameraEntity || !player.isAlive()
                    || player.isSpectator() || player.isInvisibleTo(viewer)) continue;

            // Use the same partial tick as vanilla's entity renderer so boxes follow movement smoothly.
            float partialTick = context.deltaTracker().getGameTimeDeltaPartialTick(!world.tickRateManager().isEntityFrozen(player));
            double x = Mth.lerp(partialTick, player.xOld, player.getX());
            double y = Mth.lerp(partialTick, player.yOld, player.getY());
            double z = Mth.lerp(partialTick, player.zOld, player.getZ());
            AABB bounds = player.getBoundingBox().move(x - player.getX(), y - player.getY(), z - player.getZ()).inflate(.025);
            if (bounds.distanceToSqr(camera) > rangeSquared || !context.camera().getCullFrustum().isVisible(bounds)) continue;
            boxes.add(new DrawBox(bounds.move(-camera.x, -camera.y, -camera.z), 0, outline, 1.8f, settings.throughWalls));
        }
    }



    private static int argb(int rgb, double opacity) {
        return ((int) Math.round(Math.clamp(opacity, 0.0, 1.0) * 255.0) << 24) | (rgb & 0xFFFFFF);
    }

    @Override
    public void close() {
        closed = true;
    }

    private record DrawBox(AABB bounds, int fill, int outline, float width, boolean throughWalls) { }
    private record DrawLine(Vec3 from, Vec3 to, int color, boolean crosshair) {
        private DrawLine(Vec3 from, Vec3 to, int color) { this(from, to, color, false); }
    }
}
