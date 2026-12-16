package zenith.zov.music;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class MusicPlayerScreen extends Screen {
    private final Screen previous;
    private long opened = System.currentTimeMillis();

    public MusicPlayerScreen(Screen previous) {
        super(Component.literal("Zenith Music Island"));
        this.previous = previous;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // Transparent, mouse-enabled music overlay: does not replace the Minecraft HUD or pause game.
        MusicRenderer.drawPill(graphics, this.minecraft, true);
        MusicRenderer.drawCard(graphics, this.minecraft, mouseX, mouseY);

        int cx = this.width / 2;
        int cardBottom = ZenithMusicClient.config.yOffset + Math.round(114 * ZenithMusicClient.config.scale);
        graphics.text(this.font, "ЛКМ: кнопки • Esc: закрыть", cx - 84, cardBottom + 8, 0xffb7bac8, false);
        graphics.text(this.font, "[G] Glass  [V] Waves  [B] Show/Hide", cx - 104, cardBottom + 21, 0xffb7bac8, false);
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
        if (System.currentTimeMillis() - opened < 130L) return true;
        if (MusicRenderer.clickCard(this.minecraft, event.x(), event.y())) return true;
        int center = this.width / 2;
        int y = ZenithMusicClient.config.yOffset;
        int width = Math.round(MusicRenderer.pillWidth(this.minecraft, ZenithMusicClient.media.current()) * ZenithMusicClient.config.scale);
        if (event.y() >= y && event.y() <= y + 22 && event.x() >= center-width/2 && event.x() <= center+width/2) {
            onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        // Controls are also available as normal configurable Minecraft keybinds.
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void onClose() {
        ZenithMusicClient.config.save();
        this.minecraft.gui.setScreen(previous);
    }
}
