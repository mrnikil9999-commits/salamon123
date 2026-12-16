package zenith.zov.music;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class MusicPlayerScreen extends Screen {
    private final Screen previous;
    private long opened = System.currentTimeMillis();

    public MusicPlayerScreen(Screen previous) {
        super(Component.literal("Zenith Music Island"));
        this.previous = previous;
        MusicRenderer.setCardVisible(true);
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int bottom = ZenithMusicClient.config.yOffset + Math.round(114 * ZenithMusicClient.config.scale);
        int row = Math.min(this.height - 46, bottom + 42);
        MusicConfig cfg = ZenithMusicClient.config;
        addOption(cx - 118, row, "Glass: " + (cfg.liquidGlass ? "ON" : "OFF"), () -> cfg.liquidGlass = !cfg.liquidGlass);
        addOption(cx + 2, row, "Waves: " + (cfg.waves ? "ON" : "OFF"), () -> cfg.waves = !cfg.waves);
        addOption(cx - 118, row + 22, "Island: " + (cfg.enabled ? "ON" : "OFF"), () -> cfg.enabled = !cfg.enabled);
        addOption(cx + 2, row + 22, "Accent: " + (cfg.accent == 0xff7300ff ? "Purple" : "Blue"),
                () -> cfg.accent = cfg.accent == 0xff7300ff ? 0xff60a5fa : 0xff7300ff);
    }

    private void addOption(int x, int y, String label, Runnable change) {
        this.addRenderableWidget(Button.builder(Component.literal(label), button -> {
            change.run();
            ZenithMusicClient.config.save();
            this.rebuildWidgets();
        }).bounds(x, y, 116, 20).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // Original Dynamic Island is an overlay: never dim or replace the world.
    }

    @Override
    public boolean isInGameUi() { return true; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // Transparent, mouse-enabled music overlay: does not replace the Minecraft HUD or pause game.
        MusicRenderer.drawPill(graphics, this.minecraft, true);
        MusicRenderer.drawCard(graphics, this.minecraft, mouseX, mouseY);

        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int cx = this.width / 2;
        int cardBottom = ZenithMusicClient.config.yOffset + Math.round(114 * ZenithMusicClient.config.scale);
        graphics.text(this.font, "Управление: кнопки плеера • Esc: закрыть", cx - 112, cardBottom + 6, 0xffb7bac8, false);
        if (ZenithMusicClient.media.current() == null) {
            graphics.text(this.font, "Запустите музыку в Spotify или браузере", cx - 123, cardBottom + 36, 0xffffbca6, false);
        }
        String error = ZenithMusicClient.media.lastError();
        if (!error.isBlank()) {
            graphics.text(this.font, MusicRenderer.clip(this.minecraft, "Media: " + error, 260),
                    cx - 126, cardBottom + 49, 0xffff8a8a, false);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (System.currentTimeMillis() - opened < 300L) return true;
        if (MusicRenderer.clickCard(this.minecraft, event.x(), event.y())) return true;
        int center = this.width / 2;
        int y = ZenithMusicClient.config.yOffset;
        int width = Math.round(MusicRenderer.pillWidth(this.minecraft, ZenithMusicClient.media.current()) * ZenithMusicClient.config.scale);
        if (event.y() >= y && event.y() <= y + 22 && event.x() >= center-width/2 && event.x() <= center+width/2) {
            onClose();
            return true;
        }
        if (super.mouseClicked(event, doubleClick)) return true;
        // Zenith closes the expanded island when clicking outside the card.
        onClose();
        return true;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void onClose() {
        MusicRenderer.setCardVisible(false);
        ZenithMusicClient.config.save();
        this.minecraft.gui.setScreen(previous);
    }
}
