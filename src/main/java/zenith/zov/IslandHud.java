package zenith.zov;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class IslandHud {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static String notice = "";
    private static long noticeEnd = 0L;
    private static long lastFrame = 0L;
    private static float animatedWidth = 0f;
    private static float animatedHealth = 20f;

    private IslandHud() {}

    public static void notify(String message) {
        notice = message == null ? "" : message;
        noticeEnd = System.currentTimeMillis() + 3300L;
    }

    public static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        ZenithConfig cfg = ZenithClient.config;
        Minecraft mc = Minecraft.getInstance();
        if (cfg == null || !cfg.enabled || mc.player == null) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean hasNotice = cfg.showNotifications && now < noticeEnd && !notice.isEmpty();
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int y = cfg.verticalOffset;
        int targetWidth = hasNotice ? Math.max(190, 36 + mc.font.width(notice)) : cfg.compact ? 112 : 206;
        int h = cfg.compact ? 25 : 37;

        if (lastFrame == 0L || now - lastFrame > 500L) animatedWidth = targetWidth;
        float dt = Math.max(0f, Math.min(1f, (now - lastFrame) / 1000f));
        lastFrame = now;
        float easing = 1f - (float)Math.exp(-dt * 14f);
        animatedWidth += (targetWidth - animatedWidth) * easing;
        animatedHealth += (mc.player.getHealth() - animatedHealth) * easing;

        int w = Math.max(70, Math.round(animatedWidth));
        int x = (screenWidth - w) / 2;

        // Pure GUI rendering: no invasive mixins, no shader state leakage.
        pill(graphics, x - 2, y + 2, w + 4, h + 3, 0x66000000);
        pill(graphics, x, y, w, h, 0xf2181b25);
        pill(graphics, x + 1, y + 1, w - 2, h - 2, 0xef10131a);
        graphics.fill(x + 13, y + 8, x + 16, y + 11, cfg.accent);

        if (hasNotice) {
            graphics.text(mc.font, clip(notice, 55), x + 24, y + (h - 9) / 2, 0xffffffff, true);
            int progress = (int) (Math.max(0L, noticeEnd - now) * (w - 24) / 3300L);
            graphics.fill(x + 12, y + h - 5, x + 12 + progress, y + h - 3, cfg.accent);
            return;
        }

        if (cfg.compact) {
            String label = cfg.showClock ? LocalTime.now().format(CLOCK) : "ZENITH";
            centerText(graphics, mc, label, screenWidth / 2, y + 8, 0xffebefff);
            return;
        }

        int left = x + 23;
        String header = cfg.showClock ? LocalTime.now().format(CLOCK) : "ZENITH";
        graphics.text(mc.font, header, left, y + 7, 0xffffffff, false);

        if (cfg.showCoordinates) {
            var pos = mc.player.blockPosition();
            String coords = "XYZ " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
            graphics.text(mc.font, clip(coords, 27), left, y + 20, 0xffaeb9ca, false);
        } else {
            graphics.text(mc.font, "DYNAMIC ISLAND", left, y + 20, 0xffaeb9ca, false);
        }

        if (cfg.showHealth) {
            int hp = Math.max(0, Math.round(animatedHealth));
            graphics.text(mc.font, hp + " HP", x + w - 44, y + 7, hp <= 6 ? 0xffff758a : 0xffd9e7ff, false);
            int bar = Math.max(0, Math.min(48, (int) (animatedHealth / 20f * 48f)));
            graphics.fill(x + w - 59, y + 23, x + w - 11, y + 26, 0xff333d4b);
            graphics.fill(x + w - 59, y + 23, x + w - 59 + bar, y + 26, hp <= 6 ? 0xffff6579 : cfg.accent);
        }
    }

    private static String clip(String text, int limit) {
        return text.length() <= limit ? text : text.substring(0, limit - 1) + "…";
    }

    private static void centerText(GuiGraphicsExtractor g, Minecraft mc, String text, int x, int y, int color) {
        g.text(mc.font, text, x - mc.font.width(text) / 2, y, color, false);
    }

    private static void pill(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        if (w < 8 || h < 8) return;
        g.fill(x + 5, y, x + w - 5, y + h, color);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, color);
        g.fill(x, y + 5, x + w, y + h - 5, color);
    }
}
