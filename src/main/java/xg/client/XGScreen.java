package xg.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** XG CLIENT settings menu (green theme). Open with Right Shift. */
public class XGScreen extends Screen {
    private final Screen parent;

    public XGScreen(Screen parent) {
        super(Text.literal("XG CLIENT"));
        this.parent = parent;
    }

    private static Text label(String name, boolean on) {
        return Text.literal(name + ": " + (on ? "§aON" : "§cOFF"));
    }

    private void toggle(String name, int col, int row, Supplier<Boolean> get, Consumer<Boolean> set) {
        int x = width / 2 + (col == 0 ? -155 : 5);
        int y = 50 + row * 24;
        addDrawableChild(ButtonWidget.builder(label(name, get.get()), btn -> {
            set.accept(!get.get());
            btn.setMessage(label(name, get.get()));
            XGConfig.save();
        }).dimensions(x, y, 150, 20).build());
    }

    @Override
    protected void init() {
        toggle("HUD", 0, 0, () -> XGConfig.hud, v -> XGConfig.hud = v);
        toggle("FPS", 0, 1, () -> XGConfig.fps, v -> XGConfig.fps = v);
        toggle("CPS", 0, 2, () -> XGConfig.cps, v -> XGConfig.cps = v);
        toggle("Coordinates", 0, 3, () -> XGConfig.coords, v -> XGConfig.coords = v);
        toggle("Ping", 0, 4, () -> XGConfig.ping, v -> XGConfig.ping = v);
        toggle("Keystrokes", 1, 0, () -> XGConfig.keystrokes, v -> XGConfig.keystrokes = v);
        toggle("Toggle Sprint", 1, 1, () -> XGConfig.toggleSprint, v -> XGConfig.toggleSprint = v);
        toggle("Fullbright", 1, 2, () -> XGConfig.fullbright, v -> XGConfig.fullbright = v);
        toggle("Zoom (C)", 1, 3, () -> XGConfig.zoom, v -> XGConfig.zoom = v);

        addDrawableChild(ButtonWidget.builder(Text.literal("§aApply performance preset"), btn -> {
            XGClient.applyPreset();
            btn.setMessage(Text.literal("§aDone!"));
        }).dimensions(width / 2 - 155, 50 + 5 * 24 + 6, 310, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Close"), btn -> close())
                .dimensions(width / 2 - 155, 50 + 6 * 24 + 12, 310, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.fill(0, 0, width, 3, XGClient.GREEN);
        context.fill(0, height - 3, width, height, XGClient.GREEN);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("§a§lXG CLIENT"), width / 2, 20, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("§7Right Shift = menu  |  C = zoom"), width / 2, 33, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }
}
