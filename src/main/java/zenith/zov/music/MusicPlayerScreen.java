package zenith.zov.music;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Zenith music card as a transparent in-world overlay, without unrelated
 * vanilla widgets or a foreign options panel. Only the original island is
 * visible; configurable features can be toggled with G/V/B or config JSON.
 */
public final class MusicPlayerScreen extends Screen {
    private final Screen previous;
    private final long openedAt = System.currentTimeMillis();

    public MusicPlayerScreen(Screen previous) {
        super(Component.literal("Zenith Music Island"));
        this.previous = previous;
        MusicRenderer.setCardVisible(true);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean isInGameUi() { return true; }
    @Override public void extractBackground(GuiGraphicsExtractor graphics,int mouseX,int mouseY,float delta) {
        // Original Dynamic Island does not darken the Minecraft world.
    }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics,int mouseX,int mouseY,float delta) {
        MusicRenderer.drawPill(graphics,this.minecraft,true);
        MusicRenderer.drawCard(graphics,this.minecraft,mouseX,mouseY);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubleClick) {
        if (System.currentTimeMillis() - openedAt < 300L) return true;
        if (MusicRenderer.clickCard(this.minecraft,event.x(),event.y())) return true;
        // Outside click closes the card, mirroring MusicPlayerCard.handleClick.
        onClose();
        return true;
    }

    @Override public boolean keyPressed(KeyEvent event) {
        MusicConfig cfg = ZenithMusicClient.config;
        if (event.key() == InputConstants.KEY_G) {
            cfg.liquidGlass = !cfg.liquidGlass;
        } else if (event.key() == InputConstants.KEY_H) {
            cfg.useOriginalFont = !cfg.useOriginalFont;
        } else if (event.key() == InputConstants.KEY_V) {
            cfg.waves = !cfg.waves;
        } else if (event.key() == InputConstants.KEY_B) {
            cfg.backdropBlur = !cfg.backdropBlur;
        } else if (event.key() == InputConstants.KEY_K) {
            ZenithMusicClient.media.command(MediaService.Command.PLAY_PAUSE);
            return true;
        } else if (event.key() == InputConstants.KEY_J) {
            ZenithMusicClient.media.command(MediaService.Command.PREVIOUS);
            return true;
        } else if (event.key() == InputConstants.KEY_L) {
            ZenithMusicClient.media.command(MediaService.Command.NEXT);
            return true;
        } else {
            return super.keyPressed(event);
        }
        cfg.save();
        return true;
    }

    @Override public void onClose() {
        MusicRenderer.setCardVisible(false);
        ZenithMusicClient.config.save();
        this.minecraft.gui.setScreen(previous);
    }
}
