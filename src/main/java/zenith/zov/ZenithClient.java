package zenith.zov;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class ZenithClient implements ClientModInitializer {
    public static final String MOD_ID = "zenithdlc";
    public static ZenithConfig config;
    private static float lastHealth = -1;
    private static boolean hadPlayer = false;

    @Override
    public void onInitializeClient() {
        config = ZenithConfig.load();

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "general"));
        KeyMapping settings = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.zenithdlc.settings", InputConstants.Type.KEYBOARD, InputConstants.KEY_RIGHT_SHIFT, category)
        );
        KeyMapping toggle = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.zenithdlc.toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_O, category)
        );
        KeyMapping notify = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.zenithdlc.notify", InputConstants.Type.KEYBOARD, InputConstants.KEY_P, category)
        );

        HudElementRegistry.attachElementBefore(
            VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath(MOD_ID, "dynamic_island"),
            IslandHud::extract
        );
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (settings.consumeClick()) {
                client.gui.setScreen(new ZenithSettingsScreen(client.gui.screen()));
            }
            while (toggle.consumeClick()) {
                config.enabled = !config.enabled;
                config.save();
                IslandHud.notify(config.enabled ? "Dynamic Island включён" : "Dynamic Island выключен");
            }
            while (notify.consumeClick()) {
                IslandHud.notify("Zenith готов к работе");
            }
            trackHealth(client);
        });
    }

    private static void trackHealth(Minecraft client) {
        if (client.player == null) {
            lastHealth = -1;
            hadPlayer = false;
            return;
        }
        if (!hadPlayer) {
            hadPlayer = true;
            IslandHud.notify("Добро пожаловать в Zenith");
        }
        float health = client.player.getHealth();
        if (lastHealth >= 0 && health < lastHealth - 0.1f) {
            if (health <= 6) {
                IslandHud.notify("Мало здоровья! " + Math.round(health) + " HP");
            } else {
                IslandHud.notify("Получен урон");
            }
        }
        lastHealth = health;
    }
}
