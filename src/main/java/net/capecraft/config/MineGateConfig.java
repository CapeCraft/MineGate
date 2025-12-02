package net.capecraft.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public class MineGateConfig {

    // Config instance
    public static ConfigValues config = new ConfigValues();

    /**
     * The config values
     */
    public static class ConfigValues {
        public boolean debug = false;
        public boolean logConnections = false;
        public int port = 3000;
        public int timeout = 5000;
        public Map<String, String> auth_urls = Map.of(
                "mojang", "https://sessionserver.mojang.com/session/minecraft/hasJoined",
                "minehut", "https://api.minehut.com/mitm/proxy/session/minecraft/hasJoined"
        );
    }

    public static void loadConfig(Path directory) {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Path configFile = directory.resolve("config.json");

        try {
            // Create data directory
            Files.createDirectories(configFile.getParent());

            // Check Config file
            if (!configFile.toFile().exists()) {
                try {
                    Writer writer = new FileWriter(configFile.toFile());
                    gson.toJson(config, writer);
                    writer.flush();
                    writer.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }

            // Load Config
            Reader reader = new FileReader(configFile.toFile());
            config = gson.fromJson(reader, ConfigValues.class);
            reader.close();
        } catch(IOException exception) {
            if(configFile.toFile().delete()) {
                loadConfig(directory);
            }
        }
    }
}
