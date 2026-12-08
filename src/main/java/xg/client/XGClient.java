package xg.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class XGClient implements ClientModInitializer {
    public static final int GREEN = 0xFF22E06B;
    private static final int DARK = 0x90000000;

    private static KeyBinding menuKey;
    private static KeyBinding zoomKey;

    private static final Deque<Long> leftClicks = new ArrayDeque<>();
    private static final Deque<Long> rightClicks = new ArrayDeque<>();
    private static boolean wasLeft, wasRight;

    private static boolean zooming;
    private static int savedFov;
    private static boolean fullbrightApplied;

    @Override
    public void onInitializeClient() {
        XGConfig.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("xgclient", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.xgclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        zoomKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.xgclient.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, category));

        ClientTickEvents.END_CLIENT_TICK.register(XGClient::onTick);

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT, Identifier.of("xgclient", "hud"), XGClient::renderHud);

        // Green theme + XG button on title screen and pause menu
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof TitleScreen || screen instanceof GameMenuScreen) {
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("§aXG CLIENT"),
                        b -> client.setScreen(new XGScreen(screen))).dimensions(6, 8, 80, 20).build());
                ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> {
                    ctx.fill(0, 0, s.width, 3, GREEN);
                    ctx.fill(0, s.height - 3, s.width, s.height, GREEN);
                });
            }
        });

        // First launch: apply a light performance preset once
        ClientTickEvents.START_CLIENT_TICK.register(new ClientTickEvents.StartTick() {
            private boolean done;

            @Override
            public void onStartTick(MinecraftClient client) {
                if (done) return;
                done = true;
                if (!XGConfig.presetApplied) {
                    applyPreset();
                }
            }
        });
    }

    /** Settings that help mid-range PCs without hurting gameplay. */
    public static void applyPreset() {
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.options.getViewDistance().setValue(8);
            mc.options.getSimulationDistance().setValue(6);
            mc.options.getEntityDistanceScaling().setValue(0.75);
            mc.options.getParticles().setValue(ParticlesMode.DECREASED);
            mc.options.getCloudRenderMode().setValue(CloudRenderMode.OFF);
            mc.options.getBiomeBlendRadius().setValue(1);
            mc.options.getMaxFps().setValue(144);
            mc.options.getEnableVsync().setValue(false);
            mc.options.write();
        } catch (Throwable ignored) {
        }
        XGConfig.presetApplied = true;
        XGConfig.save();
    }

    private static void trim(Deque<Long> q, long now) {
        while (!q.isEmpty() && now - q.peekFirst() > 1000) q.pollFirst();
    }

    private static void onTick(MinecraftClient client) {
        long now = System.currentTimeMillis();

        while (menuKey.wasPressed()) {
            client.setScreen(new XGScreen(null));
        }

        // CPS
        boolean left = client.options.attackKey.isPressed();
        boolean right = client.options.useKey.isPressed();
        if (left && !wasLeft) leftClicks.addLast(now);
        if (right && !wasRight) rightClicks.addLast(now);
        wasLeft = left;
        wasRight = right;
        trim(leftClicks, now);
        trim(rightClicks, now);

        if (client.player == null) return;

        // Toggle sprint
        if (XGConfig.toggleSprint
                && client.options.forwardKey.isPressed()
                && !client.player.isSneaking()
                && !client.player.horizontalCollision
                && client.player.getHungerManager().getFoodLevel() > 6) {
            client.player.setSprinting(true);
        }

        // Fullbright (client-side night vision, no particles/icon)
        if (XGConfig.fullbright) {
            client.player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.NIGHT_VISION, 420, 0, false, false, false));
            fullbrightApplied = true;
        } else if (fullbrightApplied) {
            client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            fullbrightApplied = false;
        }

        // Zoom (hold C)
        boolean wantZoom = XGConfig.zoom && zoomKey.isPressed() && client.currentScreen == null;
        if (wantZoom && !zooming) {
            savedFov = client.options.getFov().getValue();
            client.options.getFov().setValue(30);
            zooming = true;
        } else if (!wantZoom && zooming) {
            client.options.getFov().setValue(savedFov);
            zooming = false;
        }
    }

    private static void renderHud(DrawContext ctx, RenderTickCounter tick) {
        if (!XGConfig.hud) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.player == null) return;
        TextRenderer tr = mc.textRenderer;

        List<String> lines = new ArrayList<>();
        if (XGConfig.fps) lines.add("§aFPS §f" + mc.getCurrentFps());
        if (XGConfig.cps) lines.add("§aCPS §f" + leftClicks.size() + " | " + rightClicks.size());
        if (XGConfig.ping && mc.getNetworkHandler() != null) {
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (e != null) lines.add("§aPING §f" + e.getLatency() + "ms");
        }
        if (XGConfig.coords) {
            lines.add("§aXYZ §f" + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ());
        }

        int x = 6, y = 34;
        for (String s : lines) {
            int w = tr.getWidth(s) + 10;
            ctx.fill(x, y, x + w, y + 13, DARK);
            ctx.fill(x, y, x + 2, y + 13, GREEN);
            ctx.drawText(tr, s, x + 6, y + 3, 0xFFFFFFFF, true);
            y += 15;
        }

        if (XGConfig.keystrokes) {
            int sw = ctx.getScaledWindowWidth();
            int sh = ctx.getScaledWindowHeight();
            int size = 20, gap = 2;
            int cx = sw - 3 * size - 2 * gap - 8;
            int cy = sh - 2 * size - gap - 30;
            key(ctx, tr, "W", cx + size + gap, cy, size, mc.options.forwardKey.isPressed());
            key(ctx, tr, "A", cx, cy + size + gap, size, mc.options.leftKey.isPressed());
            key(ctx, tr, "S", cx + size + gap, cy + size + gap, size, mc.options.backKey.isPressed());
            key(ctx, tr, "D", cx + 2 * (size + gap), cy + size + gap, size, mc.options.rightKey.isPressed());
        }
    }

    private static void key(DrawContext ctx, TextRenderer tr, String label, int x, int y, int size, boolean down) {
        ctx.fill(x, y, x + size, y + size, down ? GREEN : DARK);
        ctx.drawText(tr, label, x + (size - tr.getWidth(label)) / 2, y + (size - 8) / 2,
                down ? 0xFF000000 : 0xFFFFFFFF, false);
    }
}
