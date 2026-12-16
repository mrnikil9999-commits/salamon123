package zenith.zov;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ZenithSettingsScreen extends Screen {
    private final Screen parent;

    public ZenithSettingsScreen(Screen parent) {
        super(Component.literal("Zenith Dynamic Island"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int left = cx - 156;
        int top = Math.max(46, this.height / 2 - 103);
        addButton(left, top + 36, "HUD", "Enabled: " + yes(ZenithClient.config.enabled), () -> ZenithClient.config.enabled = !ZenithClient.config.enabled);
        addButton(left + 160, top + 36, "Clock", "Clock: " + yes(ZenithClient.config.showClock), () -> ZenithClient.config.showClock = !ZenithClient.config.showClock);
        addButton(left, top + 62, "Coordinates", "Coordinates: " + yes(ZenithClient.config.showCoordinates), () -> ZenithClient.config.showCoordinates = !ZenithClient.config.showCoordinates);
        addButton(left + 160, top + 62, "Health", "Health: " + yes(ZenithClient.config.showHealth), () -> ZenithClient.config.showHealth = !ZenithClient.config.showHealth);
        addButton(left, top + 88, "Notifications", "Notifications: " + yes(ZenithClient.config.showNotifications), () -> ZenithClient.config.showNotifications = !ZenithClient.config.showNotifications);
        addButton(left + 160, top + 88, "Compact", "Compact: " + yes(ZenithClient.config.compact), () -> ZenithClient.config.compact = !ZenithClient.config.compact);
        addButton(left, top + 114, "Blue", "Blue theme", () -> ZenithClient.config.accent = 0xff6ba5ff);
        addButton(left + 160, top + 114, "Purple", "Purple theme", () -> ZenithClient.config.accent = 0xffb98cff);
        addButton(left, top + 140, "Mint", "Mint theme", () -> ZenithClient.config.accent = 0xff68e4c2);
        addButton(left + 160, top + 140, "Rose", "Rose theme", () -> ZenithClient.config.accent = 0xffff80a8);
        this.addRenderableWidget(Button.builder(Component.literal("Done"), btn -> onClose())
            .bounds(cx - 76, top + 174, 152, 20).build());
    }

    private static String yes(boolean value) {
        return value ? "ON" : "OFF";
    }

    private void addButton(int x, int y, String id, String label, Runnable action) {
        this.addRenderableWidget(Button.builder(Component.literal(label), button -> {
            action.run();
            ZenithClient.config.save();
            this.rebuildWidgets();
        }).bounds(x, y, 152, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int cx = this.width / 2;
        int top = Math.max(46, this.height / 2 - 103);
        graphics.fill(cx - 163, top - 8, cx + 163, top + 206, 0xd0181b24);
        graphics.fill(cx - 163, top - 8, cx + 163, top - 5, ZenithClient.config.accent);
        graphics.text(this.font, "ZENITH  /  DYNAMIC ISLAND", cx - 150, top + 8, 0xffffffff, true);
        graphics.text(this.font, "Fabric 26.3  •  Appearance and HUD", cx - 150, top + 23, 0xffb8bfd0, false);
    }

    @Override
    public void onClose() {
        ZenithClient.config.save();
        this.minecraft.gui.setScreen(parent);
    }
}
