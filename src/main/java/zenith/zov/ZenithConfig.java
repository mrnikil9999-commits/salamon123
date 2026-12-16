package zenith.zov;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ZenithConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("zenith-dynamic-island.json");

    public boolean enabled = true;
    public boolean showClock = true;
    public boolean showCoordinates = true;
    public boolean showHealth = true;
    public boolean showNotifications = true;
    public boolean compact = false;
    public int accent = 0xff6ba5ff;
    public int verticalOffset = 6;

    public static ZenithConfig load() {
        if (Files.exists(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                ZenithConfig config = GSON.fromJson(reader, ZenithConfig.class);
                if (config != null) {
                    config.verticalOffset = Math.max(0, Math.min(64, config.verticalOffset));
                    config.accent |= 0xff000000;
                    return config;
                }
            } catch (Exception e) {
                System.err.println("[Zenith] Could not load config: " + e.getMessage());
            }
        }
        ZenithConfig config = new ZenithConfig();
        config.save();
        return config;
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            System.err.println("[Zenith] Could not save config: " + e.getMessage());
        }
    }
}
