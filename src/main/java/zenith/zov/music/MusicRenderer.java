package zenith.zov.music;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import zenith.zov.music.graphics.ZenithSdf;
import zenith.zov.music.graphics.ZenithBackdropBlur;
import zenith.zov.music.graphics.ZenithMsdfFont;
import zenith.zov.music.graphics.ZenithMsdfFont.Weight;

public final class MusicRenderer {
    // Measured from the original Zenith MusicStatus and MusicPlayerCard (Minecraft 1.21.8).
    public static final int PILL_H = 15;
    public static final int CARD_W = 160;
    public static final int CARD_H = 95;
    public static final int CARD_GAP = 3;
    private static final ZenithAnimation WIDTH = new ZenithAnimation(150, ZenithAnimation.Ease.CUBIC_IN_OUT, 48f);
    private static final ZenithAnimation APPEAR = new ZenithAnimation(300, ZenithAnimation.Ease.CUBIC_OUT, 0f);
    private static final ZenithAnimation CARD_EXPAND = new ZenithAnimation(300, ZenithAnimation.Ease.CUBIC_OUT, 0f);
    private static final ZenithAnimation PROGRESS = new ZenithAnimation(300, ZenithAnimation.Ease.CUBIC_OUT, 0f);
    private static final ZenithAnimation[] WAVES = new ZenithAnimation[4];
    private static final ZenithAnimation[] HOVERS = new ZenithAnimation[3];
    private static boolean cardVisible = false;

    static {
        for (int i=0; i<4; i++) WAVES[i] = new ZenithAnimation(50, ZenithAnimation.Ease.CUBIC_OUT, 0f);
        for (int i=0; i<3; i++) HOVERS[i] = new ZenithAnimation(100, ZenithAnimation.Ease.CUBIC_OUT, 0f);
    }
    public static void setCardVisible(boolean visible) {
        cardVisible = visible;
        // Start the transition *before* swapping screens: the close animation
        // then continues on the regular HUD instead of disappearing abruptly.
        CARD_EXPAND.update(visible ? 1f : 0f);
    }


    private MusicRenderer() {}

    public static void renderHud(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof MusicPlayerScreen) return;
        if (mc.player == null || mc.gui.hud.isHidden()) return;
        drawPill(graphics, mc, true);
        // Original MusicPlayerCard remains visible during its 300 ms CUBIC_OUT
        // closing animation, even after the interactive screen was dismissed.
        if (CARD_EXPAND.value() > 0.01f) {
            drawCard(graphics, mc, -999, -999);
        }
    }

    public static int pillWidth(Minecraft mc, MediaService.Track track) {
        if (track == null) return 48;
        String t = truncate(track.title(),Weight.BOLD,7.0f,90.0f);
        return Math.max(26, Math.round(26.0f+ZenithMsdfFont.width(t,Weight.BOLD,7.0f)));
    }

    public static void drawPill(GuiGraphicsExtractor g, Minecraft mc, boolean animated) {
        MusicConfig config = ZenithMusicClient.config;
        if (config == null || !config.enabled) return;
        MediaService.Track t = ZenithMusicClient.media.current();
        float currentPillW = WIDTH.update(pillWidth(mc, t));
        float currentAlpha = APPEAR.update(t != null || !config.autoHide ? 1f : 0f);
        if (t == null && currentAlpha < 0.015f) return;
        MusicArtwork.update(mc, t == null ? null : t.artwork());

        float scale = config.scale;
        int w = Math.max(45, Math.round(currentPillW * scale));
        int h = Math.round(PILL_H * scale);
        int x = (mc.getWindow().getGuiScaledWidth() - w) / 2;
        int y = config.yOffset;

        // Original Zenith pill is dark, very compact, with subtle inset glass and purple accents.
        if(config.backdropBlur) ZenithBackdropBlur.render(g,x,y,w,h,h*.42f,
                config.liquidGlass ? 0xfff0f0f0 : 0xff151515,currentAlpha);
        pill(g, x - 1, y + 1, w + 2, h + 2, h*0.42f, fade(0x66000000, currentAlpha));
        pill(g, x, y, w, h, h*0.42f, fade(config.liquidGlass ? 0x18ffffff : 0xd8151515, currentAlpha));
        pill(g, x + 1, y + 1, w - 2, h - 2, h*0.38f, fade(config.liquidGlass ? 0x18ffffff : 0x28ffffff, currentAlpha));

        if (t == null) {
            center(g, mc, "ZENITH", x + w / 2, y + (h - 8) / 2, fade(0xffffffff, currentAlpha));
            return;
        }
        int art = Math.max(9, Math.round(10 * scale));
        int artX = x + Math.round(6 * scale), artY = y + (h - art) / 2;
        drawArtwork(g, artX, artY, art, config.accent, currentAlpha);
        int textColor = config.liquidGlass ? fade(0xff14151e, currentAlpha) : fade(0xfff9f8ff, currentAlpha);
        int tx = artX + art + Math.round(4 * scale);
        String title = truncate(t.title(),Weight.BOLD,7.0f*scale,90.0f*scale);
        ZenithMsdfFont.draw(g, Weight.BOLD, title, tx, y + (h - 8) / 2f, 7.0f*scale, textColor);
        if (config.waves && t.playing()) waves(g, x + w + Math.round(6 * scale), y + h / 2, config.accent, scale, currentAlpha);
    }

    public static void drawCard(GuiGraphicsExtractor g, Minecraft mc, int mouseX, int mouseY) {
        MediaService.Track t = ZenithMusicClient.media.current();
        MusicConfig config = ZenithMusicClient.config;
        float a = CARD_EXPAND.update(cardVisible ? 1f : 0f);
        if (a < .01f) return;
        int cx = mc.getWindow().getGuiScaledWidth() / 2;
        int w = Math.round(CARD_W * config.scale), h = Math.round(CARD_H * config.scale);
        int x = cx - w / 2;
        int y = config.yOffset + Math.round((PILL_H + CARD_GAP) * config.scale);
        // Original Zenith card expands from the pill with 300 ms CUBIC_OUT.
        g.pose().pushMatrix();
        g.pose().translate(cx, y);
        float zoom = .84f + .16f * a;
        g.pose().scale(zoom, zoom);
        g.pose().translate(-cx, -y + 6f * (1f - a));
        if(config.backdropBlur) ZenithBackdropBlur.render(g,x,y,w,h,12f*config.scale,
                config.liquidGlass ? 0xfff0f0f0 : 0xff1a1a1a,a);
        pill(g, x - 2, y + 2, w + 4, h + 4, 14f*config.scale, fade(0x7d000000, a));
        pill(g, x, y, w, h, 12f*config.scale, fade(config.liquidGlass ? 0xccf0f0f0 : 0xee1a1a1a, a));
        pill(g, x + 1, y + 1, w - 2, h - 2, 11f*config.scale, fade(config.liquidGlass ? 0x66ffffff : 0x44333b46, a));
        int fg = config.liquidGlass ? 0xff101521 : 0xfff7f7ff;
        int secondary = config.liquidGlass ? 0xff5e677c : 0xffa6a6b1;

        int pad = Math.round(10 * config.scale);
        int art = Math.round(45 * config.scale);
        int ax = x + pad, ay = y + pad;
        MusicArtwork.update(mc, t == null ? null : t.artwork());
        drawArtwork(g, ax, ay, art, config.accent, 1f);
        int tx = ax + art + pad;
        int max = w - (tx - x) - pad;
        String title = t == null ? "Нет активного трека" : truncate(t.title(),Weight.BOLD,6.0f*config.scale,max);
        String artist = t == null ? "Spotify / браузер / плеер" : truncate(t.artist(),Weight.REGULAR,5.0f*config.scale,max);
        ZenithMsdfFont.draw(g, Weight.BOLD, title, tx, ay+2, 6.0f*config.scale, fg);
        ZenithMsdfFont.draw(g, Weight.REGULAR, artist, tx, ay+11*config.scale, 5.0f*config.scale, secondary);

        int barX = x + pad;
        int barW = w - pad * 2;
        int barY = ay + art + Math.round(5 * config.scale);
        pill(g, barX, barY, barW, Math.max(2,Math.round(2.5f*config.scale)), 1.25f, fade(config.liquidGlass ? 0x44000000 : 0x55ffffff, a));
        double prog = t != null && t.durationMs() > 0L ? Math.max(0d, Math.min(1d, (double)t.positionMs()/t.durationMs())) : 0d;
        float smoothProgress = PROGRESS.update((float)prog);
        if (smoothProgress > .001f) pill(g, barX, barY, Math.max(1,Math.round(barW*smoothProgress)), Math.max(2,Math.round(2.5f*config.scale)), 1.25f, fade(config.liquidGlass ? 0xff111111 : 0xffffffff, a));
        ZenithMsdfFont.draw(g, Weight.REGULAR, time(t == null ? 0 : t.positionMs()), barX, barY + 5, 4.5f*config.scale, secondary);
        String duration = time(t == null ? 0 : t.durationMs());
        ZenithMsdfFont.draw(g, Weight.REGULAR, duration, barX + barW - ZenithMsdfFont.width(duration,Weight.REGULAR,4.5f*config.scale), barY + 5, 4.5f*config.scale, secondary);

        int buttonSize = Math.round(18 * config.scale);
        int by = barY + Math.round(12 * config.scale);
        int mid = cx;
        drawButton(g, mid - Math.round(30 * config.scale) - buttonSize/2, by, buttonSize, 0, false, mouseX, mouseY, fg, config);
        drawButton(g, mid - buttonSize/2, by, buttonSize, 1, t != null && t.playing(), mouseX, mouseY, fg, config);
        drawButton(g, mid + Math.round(30 * config.scale) - buttonSize/2, by, buttonSize, 2, false, mouseX, mouseY, fg, config);
        g.pose().popMatrix();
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
        int by = y + pad + art + Math.round(17 * config.scale);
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

    /** Pixel-accurate original Zenith media controls; no missing font glyphs. */
    private static void drawButton(GuiGraphicsExtractor g, int x, int y, int sz, int control,
                                   boolean playing, int mx, int my, int fg, MusicConfig cfg) {
        boolean hover = mx >= x && mx <= x + sz && my >= y && my <= y + sz;
        float hovered = HOVERS[control].update(hover ? 1f : 0f);
        int base = cfg.liquidGlass ? 0x11000000 : 0x22ffffff;
        int target = cfg.liquidGlass ? 0x33000000 : 0x66ffffff;
        int blended = Math.round((base >>> 24) + ((target >>> 24) - (base >>> 24)) * hovered);
        pill(g, x, y, sz, sz, sz/2f, (blended << 24) | (base & 0x00ffffff));
        float sf = sz / 18f;
        float cx = x + sz / 2f, cy = y + sz / 2f;
        switch (control) {
            case 0 -> { // previous; original has a left triangle and narrow stop bar
                pill(g,cx-5f*sf,cy-3.5f*sf,1.5f*sf,7f*sf,.75f*sf,fg);
                triangle(g,cx-1f*sf,cy,5.5f*sf,false,fg,sf);
            }
            case 1 -> { // playing -> pause, paused -> play
                if (playing) {
                    pill(g,cx-3.5f*sf,cy-3.5f*sf,2.5f*sf,7f*sf,.75f*sf,fg);
                    pill(g,cx+1f*sf,cy-3.5f*sf,2.5f*sf,7f*sf,.75f*sf,fg);
                } else triangle(g,cx-2.5f*sf,cy,6.5f*sf,true,fg,sf);
            }
            case 2 -> { // next
                triangle(g,cx-3.5f*sf,cy,5.5f*sf,true,fg,sf);
                pill(g,cx+3.5f*sf,cy-3.5f*sf,1.5f*sf,7f*sf,.75f*sf,fg);
            }
        }
    }

    /** Port of MusicPlayerCard's original 5-step SDF triangle construction. */
    private static void triangle(GuiGraphicsExtractor g, float x, float centerY,
                                 float size, boolean right, int color, float scale) {
        float stepWidth = size/5f;
        for(int i=0;i<5;i++) {
            float height=(right ? i+1f : 5f-i)*size/5f;
            pill(g,x+i*stepWidth,centerY-height/2,stepWidth,height,.2f*scale,color);
        }
    }

    private static void drawArtwork(GuiGraphicsExtractor g, int x, int y, int sz, int accent, float alpha) {
        Identifier art = MusicArtwork.current();
        if (art != null) {
            try {
                ZenithSdf.texture(g, art, x, y, sz, sz, sz <= 12 ? 2.5f : 8f, fade(0xffffffff, alpha));
                return;
            } catch (Exception e) {
                // Gracefully fall back on the original Zenith purple placeholder.
            }
        }
        pill(g, x, y, sz, sz, sz*0.2f, fade(sz>=18 ? 0xff2a2a2a : accent, alpha));
        // The exact Zenith source texture is bundled and tracked in Git.
        // Match MusicStatus's original default artwork when no cover exists.
        ZenithSdf.texture(g, Identifier.fromNamespaceAndPath("zenithmusic","icons/avatarmusic"),
                x,y,sz,sz,sz<=12?2.5f:8f,fade(0xffffffff,alpha));
    }

    static String clip(Minecraft mc, String text, int pixels) {
        if (text == null) return "";
        String str = text;
        while (!str.isEmpty() && mc.font.width(str) > pixels) str = str.substring(0, str.length()-1);
        return str.equals(text) ? str : str.isEmpty() ? "" : str.length() > 1 ? str.substring(0, str.length()-1) + "…" : "…";
    }

    private static String truncate(String text,Weight font,float size,float maxWidth) {
        if(text==null) return "";
        if(ZenithMsdfFont.width(text,font,size) <= maxWidth) return text;
        String str=text;
        while(str.length()>1 && ZenithMsdfFont.width(str+"..",font,size)>maxWidth) {
            str=str.substring(0,str.length()-1);
        }
        return str+"..";
    }

    private static void waves(GuiGraphicsExtractor g, int x, int middleY, int accent, float scale, float alpha) {
        long ms = System.currentTimeMillis();
        for (int i=0; i<4; i++) {
            double phase = (ms % 10000L) / 400.0 + i * 0.9;
            float target = (float)(2.0 + Math.abs(Math.sin(phase)) * 8.0);
            float barHeight = WAVES[i].update(target);
            int bx = x + Math.round(i * 2.5f * scale);
            float bh = barHeight * scale;
            pill(g, bx, middleY - bh/2f, Math.max(1.25f,1.5f*scale), bh, 0.5f*scale, fade(accent,alpha));
        }
    }

    private static void center(GuiGraphicsExtractor g, Minecraft mc, String t, int centerX, int y, int color) {
        float width=ZenithMsdfFont.width(t,Weight.BOLD,6.0f);
        ZenithMsdfFont.draw(g,Weight.BOLD,t,centerX-width/2,y,6f,color);
    }
    private static int fade(int color, float a) {
        return (((int)(((color>>>24)&255) * Math.max(0,Math.min(1,a))))<<24) | (color&0xffffff);
    }
    private static void pill(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int color) {
        ZenithSdf.rect(g, x, y, w, h, radius, color);
    }

    private static String time(long millis) {
        long seconds = Math.max(0,millis) / 1000;
        return seconds/60 + ":" + String.format(java.util.Locale.ROOT,"%02d",seconds%60);
    }
}
