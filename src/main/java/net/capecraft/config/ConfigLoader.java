package net.capecraft.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

public class ConfigLoader {

    public static MineGateConfig loadConfig(Path directory) {
        MineGateConfig config = new MineGateConfig();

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
            config = gson.fromJson(reader, MineGateConfig.class);
            reader.close();

            // Sort the auth URLs
            config.auth_urls.sort(Comparator.comparingInt(MineGateConfig.AuthUrls::priority));
        } catch(IOException exception) {
            if(configFile.toFile().delete()) {
                return loadConfig(directory);
            }
        }

        return config;
    }
}
