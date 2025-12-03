package net.capecraft;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import net.capecraft.config.ConfigLoader;
import net.capecraft.config.MineGateConfig;
import net.capecraft.server.WebServer;
import org.slf4j.Logger;

import java.nio.file.Path;

@Plugin(id = "minegate", authors = "james090500", version = "0.0.1", description = "Handle multiple authentication methods")
public class MineGate {

    public static ProxyServer server;
    public static Logger logger;
    private final WebServer webServer;
    public static MineGateConfig config;

    @Inject
    public MineGate(ProxyServer server, Logger logger, @DataDirectory Path dataDirectory) {
        MineGate.server = server;
        MineGate.logger = logger;

        config = ConfigLoader.loadConfig(dataDirectory);

        webServer = new WebServer();
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        webServer.start();
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        webServer.stop();
    }

    /**
     * A simple debug method so I dont need to do this check each time
     * @param msg The message to output
     */
    public static void debug(String msg) {
        if(MineGate.config.debug) {
            MineGate.logger.info(msg);
        }
    }
}