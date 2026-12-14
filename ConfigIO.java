package com.auctionhud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loads/saves config/auctionhud.json */
public final class ConfigIO {
    private static final Logger LOG = LoggerFactory.getLogger("auctionhud");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigIO() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("auctionhud.json");
    }

    public static AuctionConfig load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                AuctionConfig c = GSON.fromJson(Files.readString(f), AuctionConfig.class);
                if (c != null) return c;
            }
        } catch (Exception e) {
            LOG.warn("Could not read auctionhud.json, using defaults", e);
        }
        AuctionConfig c = new AuctionConfig();
        save(c);
        return c;
    }

    public static void save(AuctionConfig c) {
        try {
            Files.writeString(file(), GSON.toJson(c));
        } catch (IOException e) {
            LOG.warn("Could not save auctionhud.json", e);
        }
    }
}
