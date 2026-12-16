package zenith.zov.music;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class MusicRenderer {
    // Measured from the original Zenith MusicStatus and MusicPlayerCard (Minecraft 1.21.8).
    public static final int PILL_H = 16;
    public static final int CARD_W = 160;
    public static final int CARD_H = 95;
    public static final int CARD_GAP = 3;
    private static float currentPillW = 48f;
    private static float currentAlpha = 0f;
    private static long lastFrame;

    private MusicRenderer() {}

    public static void renderHud(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof MusicPlayerScreen) return;
        if (mc.player == null || mc.gui.hud.isHidden()) return;
        drawPill(graphics, mc, true);
    }

    public static int pillWidth(Minecraft mc, MediaService.Track track) {
        if (track == null) return 48;
        String t = clip(mc, track.title(), 89);
        return Math.max(52, Math.min(125, 6 + 10 + 4 + mc.font.width(t) + 6));
    }

    public static void drawPill(GuiGraphicsExtractor g, Minecraft mc, boolean animated) {
        MusicConfig config = ZenithMusicClient.config;
        if (config == null || !config.enabled) return;
        MediaService.Track t = ZenithMusicClient.media.current();
        long now = System.currentTimeMillis();
        float dt = lastFrame == 0L ? 1f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;

        int targetWidth = pillWidth(mc, t);
        float rate = 1f - (float)Math.exp(-dt * 13f);
        currentPillW += (targetWidth - currentPillW) * rate;
        float targetAlpha = (t != null || !config.autoHide) ? 1f : 0f;
        currentAlpha += (targetAlpha - currentAlpha) * (1f - (float)Math.exp(-dt * 10f));
        if (t == null && currentAlpha < 0.04f) return;
        MusicArtwork.update(mc, t == null ? null : t.artwork());

        float scale = config.scale;
        int w = Math.max(45, Math.round(currentPillW * scale));
        int h = Math.round(PILL_H * scale);
        int x = (mc.getWindow().getGuiScaledWidth() - w) / 2;
        int y = config.yOffset;

        // Original Zenith pill is dark, very compact, with subtle inset glass and purple accents.
        pill(g, x - 1, y + 1, w + 2, h + 2, fade(0x66000000, currentAlpha));
        pill(g, x, y, w, h, fade(config.liquidGlass ? 0xb5e7edff : 0xe8151515, currentAlpha));
        pill(g, x + 1, y + 1, w - 2, h - 2, fade(config.liquidGlass ? 0x4fffffff : 0x66252525, currentAlpha));

        if (t == null) {
            center(g, mc, "ZENITH", x + w / 2, y + (h - 8) / 2, fade(0xffffffff, currentAlpha));
            return;
        }
        int art = Math.max(9, Math.round(10 * scale));
        int artX = x + Math.round(6 * scale), artY = y + (h - art) / 2;
        drawArtwork(g, artX, artY, art, config.accent, currentAlpha);
        int textColor = config.liquidGlass ? fade(0xff14151e, currentAlpha) : fade(0xfff9f8ff, currentAlpha);
        int tx = artX + art + Math.round(4 * scale);
        String title = clip(mc, t.title(), Math.max(10, w - (tx - x) - 6));
        g.text(mc.font, title, tx, y + (h - 8) / 2, textColor, false);
        if (config.waves && t.playing()) waves(g, x + w + Math.round(6 * scale), y + h / 2, config.accent, scale, currentAlpha);
    }

    public static void drawCard(GuiGraphicsExtractor g, Minecraft mc, int mouseX, int mouseY) {
        MediaService.Track t = ZenithMusicClient.media.current();
        MusicConfig config = ZenithMusicClient.config;
        int cx = mc.getWindow().getGuiScaledWidth() / 2;
        int w = Math.round(CARD_W * config.scale), h = Math.round(CARD_H * config.scale);
        int x = cx - w / 2;
        int y = config.yOffset + Math.round((PILL_H + CARD_GAP) * config.scale);
        pill(g, x - 2, y + 2, w + 4, h + 4, 0x7d000000);
        pill(g, x, y, w, h, config.liquidGlass ? 0xe2f3f5ff : 0xf21a1a1e);
        pill(g, x + 1, y + 1, w - 2, h - 2, config.liquidGlass ? 0x66ffffff : 0x44333b46);
        int fg = config.liquidGlass ? 0xff101521 : 0xfff7f7ff;
        int secondary = config.liquidGlass ? 0xff5e677c : 0xffa6a6b1;

        int pad = Math.round(10 * config.scale);
        int art = Math.round(45 * config.scale);
        int ax = x + pad, ay = y + pad;
        MusicArtwork.update(mc, t == null ? null : t.artwork());
        drawArtwork(g, ax, ay, art, config.accent, 1f);
        int tx = ax + art + pad;
        int max = w - (tx - x) - pad;
        String title = t == null ? "Нет активного трека" : clip(mc, t.title(), max);
        String artist = t == null ? "Spotify / браузер / плеер" : clip(mc, t.artist(), max);
        g.text(mc.font, title, tx, ay + 2, fg, true);
        g.text(mc.font, artist, tx, ay + Math.round(14 * config.scale), secondary, false);

        int barX = x + pad;
        int barW = w - pad * 2;
        int barY = ay + art + Math.round(5 * config.scale);
        g.fill(barX, barY, barX + barW, barY + 3, config.liquidGlass ? 0x44000000 : 0x55ffffff);
        double prog = t != null && t.durationMs() > 0L ? Math.max(0d, Math.min(1d, (double)t.positionMs()/t.durationMs())) : 0d;
        g.fill(barX, barY, barX + (int)(barW * prog), barY + 3, config.accent);
        g.text(mc.font, time(t == null ? 0 : t.positionMs()), barX, barY + 5, secondary, false);
        String duration = time(t == null ? 0 : t.durationMs());
        g.text(mc.font, duration, barX + barW - mc.font.width(duration), barY + 5, secondary, false);

        int buttonSize = Math.round(18 * config.scale);
        int by = barY + Math.round(15 * config.scale);
        int mid = cx;
        drawButton(g, mid - Math.round(30 * config.scale) - buttonSize/2, by, buttonSize, "◀", mouseX, mouseY, fg, config);
        drawButton(g, mid - buttonSize/2, by, buttonSize, t != null && t.playing() ? "Ⅱ" : "▶", mouseX, mouseY, fg, config);
        drawButton(g, mid + Math.round(30 * config.scale) - buttonSize/2, by, buttonSize, "▶", mouseX, mouseY, fg, config);
        // The compact original 95px card is rendered without unrelated HUD indicators.
    }

    static boolean clickCard(Minecraft mc, double mx, double my) {
        MusicConfig config = ZenithMusicClient.config;
        int w = Math.round(CARD_W * config.scale);
        int x = (mc.getWindow().getGuiScaledWidth() - w) / 2;
        int y = config.yOffset + Math.round((PILL_H + CARD_GAP) * config.scale);
        int h = Math.round(CARD_H * config.scale);
        if (mx < x || mx > x + w || my < y || my > y + h) return false;
        int pad = Math.round(10 * config.scale), art = Math.round(45 * config.scale);
        int by = y + pad + art + Math.round(20 * config.scale);
        int sz = Math.round(18 * config.scale);
        int cx = mc.getWindow().getGuiScaledWidth() / 2;
        int delta = Math.round(30 * config.scale);
        if (near(mx, my, cx - delta, by, sz)) ZenithMusicClient.media.command(MediaService.Command.PREVIOUS);
        else if (near(mx, my, cx, by, sz)) ZenithMusicClient.media.command(MediaService.Command.PLAY_PAUSE);
        else if (near(mx, my, cx + delta, by, sz)) ZenithMusicClient.media.command(MediaService.Command.NEXT);
        return true;
    }

    private static boolean near(double mx, double my, int centerX, int y, int sz) {
        return mx >= centerX - sz/2 - 4 && mx <= centerX + sz/2 + 4 && my >= y - 5 && my <= y + sz + 7;
    }

    private static void drawButton(GuiGraphicsExtractor g, int x, int y, int sz, String icon,
                                   int mx, int my, int fg, MusicConfig cfg) {
        boolean hover = mx >= x && mx <= x + sz && my >= y && my <= y + sz;
        pill(g, x, y, sz, sz, hover ? (cfg.liquidGlass ? 0x33000000 : 0x66ffffff) : 0x22ffffff);
        Minecraft mc = Minecraft.getInstance();
        center(g, mc, icon, x + sz/2, y + (sz-8)/2, fg);
    }

    private static void drawArtwork(GuiGraphicsExtractor g, int x, int y, int sz, int accent, float alpha) {
        Identifier art = MusicArtwork.current();
        if (art != null) {
            try {
                g.blit(RenderPipelines.GUI_TEXTURED, art, x, y, 0f, 0f, sz, sz, sz, sz);
                return;
            } catch (Exception e) {
                // Gracefully fall back on the original Zenith purple placeholder.
            }
        }
        pill(g, x, y, sz, sz, fade(accent, alpha));
        if (sz >= 18) center(g, Minecraft.getInstance(), "♫", x + sz/2, y + (sz-8)/2, 0xffffffff);
    }

    static String clip(Minecraft mc, String text, int pixels) {
        if (text == null) return "";
        String str = text;
        while (!str.isEmpty() && mc.font.width(str) > pixels) str = str.substring(0, str.length()-1);
        return str.equals(text) ? str : str.isEmpty() ? "" : str.length() > 1 ? str.substring(0, str.length()-1) + "…" : "…";
    }

    private static void waves(GuiGraphicsExtractor g, int x, int middleY, int accent, float scale, float alpha) {
        long ms = System.currentTimeMillis();
        for (int i=0; i<4; i++) {
            double phase = ms / 400.0 + i * 0.9;
            int height = Math.round((float)((2 + Math.abs(Math.sin(phase)) * 8) * scale));
            int bx = x + Math.round(i * 2.5f * scale);
            g.fill(bx, middleY-height/2, bx+Math.max(1,Math.round(scale*1.5f)), middleY+(height+1)/2, fade(accent,alpha));
        }
    }

    private static void center(GuiGraphicsExtractor g, Minecraft mc, String t, int centerX, int y, int color) {
        g.text(mc.font, t, centerX - mc.font.width(t)/2, y, color, false);
    }
    private static int fade(int color, float a) {
        return (((int)(((color>>>24)&255) * Math.max(0,Math.min(1,a))))<<24) | (color&0xffffff);
    }
    private static void pill(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        if (w < 7 || h < 7) return;
        int r = Math.min(6, h/3);
        g.fill(x+r,y,x+w-r,y+h,color);
        g.fill(x+2,y+2,x+w-2,y+h-2,color);
        g.fill(x,y+r,x+w,y+h-r,color);
    }

    private static String time(long millis) {
        long seconds = Math.max(0,millis) / 1000;
        return seconds/60 + ":" + String.format(java.util.Locale.ROOT,"%02d",seconds%60);
    }
}
