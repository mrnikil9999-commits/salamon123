package zenith.zov.music;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class MusicConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("zenith-music-island.json");

    public boolean enabled = true;
    public boolean waves = true;
    public boolean useOriginalFont = true;
    public boolean liquidGlass = false;
    public boolean backdropBlur = true;
    public boolean autoHide = true;
    public int accent = 0xff7300ff;
    public int yOffset = 10;
    public float scale = 1.0f;

    public static MusicConfig load() {
        if (Files.exists(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                MusicConfig loaded = GSON.fromJson(reader, MusicConfig.class);
                if (loaded != null) {
                    loaded.yOffset = Math.max(0, Math.min(140, loaded.yOffset));
                    loaded.scale = Math.max(0.65f, Math.min(1.75f, loaded.scale));
                    loaded.accent |= 0xff000000;
                    return loaded;
                }
            } catch (Exception e) {
                System.err.println("[ZenithMusic] Config could not be loaded: " + e);
            }
        }
        MusicConfig initial = new MusicConfig();
        initial.save();
        return initial;
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(this, writer);
            }
        } catch (Exception e) {
            System.err.println("[ZenithMusic] Config could not be saved: " + e);
        }
    }
}
