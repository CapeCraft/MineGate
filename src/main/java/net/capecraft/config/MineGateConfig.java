package net.capecraft.config;

import java.util.ArrayList;
import java.util.List;

public class MineGateConfig {

    public boolean debug = false;
    public boolean logConnections = false;
    public int port = 3000;
    public int timeout = 5000;
    public List<AuthUrls> auth_urls = new ArrayList<>() {
        {
            add(new AuthUrls("mojang", 0, "https://sessionserver.mojang.com/session/minecraft/hasJoined"));
            add(new AuthUrls("minehut", 1, "https://api.minehut.com/mitm/proxy/session/minecraft/hasJoined"));
        }
    };

    public record AuthUrls(String name, int priority, String url) {}

}
