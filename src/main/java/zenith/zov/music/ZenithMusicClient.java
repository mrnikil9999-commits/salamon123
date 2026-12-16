package zenith.zov.music;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class ZenithMusicClient implements ClientModInitializer {
    public static final String MOD_ID = "zenithmusic";
    public static MusicConfig config;
    private static boolean smokeScreenOpened;
    public static final MediaService media = new MediaService();

    @Override
    public void onInitializeClient() {
        config = MusicConfig.load();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "music"));
        KeyMapping player = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.zenithmusic.player", InputConstants.Type.KEYBOARD, InputConstants.KEY_M, category));
        KeyMapping toggle = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.zenithmusic.toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_O, category));
        KeyMapping previous = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.zenithmusic.previous", InputConstants.Type.KEYBOARD, InputConstants.KEY_J, category));
        KeyMapping next = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.zenithmusic.next", InputConstants.Type.KEYBOARD, InputConstants.KEY_L, category));
        KeyMapping playPause = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.zenithmusic.pause", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, category));

        media.start();
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "music_island"), MusicRenderer::renderHud);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Headless CI can exercise the full music graphics renderer from title screen.
            // Never runs in user games without an explicit system property.
            if (Boolean.getBoolean("zenithmusic.smoke") && !smokeScreenOpened
                    && client.gui.screen() != null) {
                smokeScreenOpened = true;
                config.enabled = true;
                config.autoHide = false;
                config.liquidGlass = true;
                config.backdropBlur = true;
                client.gui.setScreen(new MusicPlayerScreen(client.gui.screen()));
            }

            while (player.consumeClick()) {
                if (client.gui.screen() instanceof MusicPlayerScreen) {
                    ((MusicPlayerScreen)client.gui.screen()).onClose();
                } else {
                    client.gui.setScreen(new MusicPlayerScreen(client.gui.screen()));
                }
            }
            while (toggle.consumeClick()) {
                config.enabled = !config.enabled;
                config.save();
            }
            while (previous.consumeClick()) media.command(MediaService.Command.PREVIOUS);
            while (next.consumeClick()) media.command(MediaService.Command.NEXT);
            while (playPause.consumeClick()) media.command(MediaService.Command.PLAY_PAUSE);
        });
    }
}
