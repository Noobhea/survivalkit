package dev.sk;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public volatile boolean flight, nightVision;
    public transient volatile boolean noclip;
    public volatile double fly = 1, move = 1, swim = 1, jump = 1, mine = 1, hunger = 1;

    private static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("survivalkit.json"); }

    static Config load() {
        try {
            Config c = new Gson().fromJson(Files.readString(path()), Config.class);
            if (c != null) return c;
        } catch (Exception ignored) { }
        return new Config();
    }

    void save() {
        try { Files.writeString(path(), new Gson().toJson(this)); } catch (Exception ignored) { }
    }
}
