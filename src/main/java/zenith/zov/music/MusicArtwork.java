package zenith.zov.music;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayInputStream;
import java.util.Arrays;

public final class MusicArtwork {
    private static final Identifier ID = Identifier.fromNamespaceAndPath("zenithmusic", "media_artwork");
    private static byte[] previous;
    private static DynamicTexture texture;
    private static boolean present;

    private MusicArtwork() {}

    public static Identifier current() { return present ? ID : null; }

    /** Must be called on Minecraft's render/client thread, never the media polling thread. */
    public static void update(Minecraft mc, byte[] imageBytes) {
        if (Arrays.equals(previous, imageBytes)) return;
        previous = imageBytes == null ? null : imageBytes.clone();
        present = false;
        if (imageBytes == null || imageBytes.length == 0 || imageBytes.length > 4_000_000) {
            return;
        }
        try {
            NativeImage decoded = NativeImage.read(new ByteArrayInputStream(imageBytes));
            if (decoded.getWidth() > 2048 || decoded.getHeight() > 2048 || decoded.getWidth() < 1 || decoded.getHeight() < 1) {
                decoded.close();
                return;
            }
            DynamicTexture newTexture = new DynamicTexture(() -> "Zenith music artwork", decoded);
            mc.getTextureManager().register(ID, newTexture);
            texture = newTexture;
            present = true;
        } catch (Throwable error) {
            System.err.println("[ZenithMusic] Artwork decode failed: " + error);
        }
    }
}
