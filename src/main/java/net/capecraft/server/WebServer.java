package net.capecraft.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.capecraft.MineGate;
import net.capecraft.config.MineGateConfig;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class WebServer {

    private final HttpServer SERVER;
    private static final String PATH_SUFFIX = "/session/minecraft/hasJoined";

    public WebServer() {
        InetSocketAddress address = new InetSocketAddress(InetAddress.getLoopbackAddress(), MineGateConfig.config.port);

        try {
            SERVER = HttpServer.create(address, 0);
            SERVER.createContext("/", this::requestHandler);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Start the web server
     */
    public void start() {
        SERVER.start();
        MineGate.logger.info("MineGate auth started on " + SERVER.getAddress());

        if(System.getProperty("mojang.sessionserver") == null) {
            MineGate.logger.warn("Can't find a valid launcher argument!");
            MineGate.logger.warn("Ensure you've set the -Dmojang.sessionserver property");
            MineGate.logger.warn("Visit the README for help");
        }
    }

    /**
     * Stop the web server
     */
    public void stop() {
        SERVER.stop(0);
        MineGate.logger.info("MineGate has shutdown");
    }

    /**
     * The request handler
     * @param exchange The HTTP Exchange
     * @throws IOException
     */
    private void requestHandler(HttpExchange exchange) throws IOException {
        URI requestUri = exchange.getRequestURI();
        String path = requestUri.getPath();
        HashMap<String, String> params = fromParams(requestUri.getQuery());

        // Only handle paths that end with the expected suffix
        if (params.get("username") == null || params.get("serverId") == null) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        // Extract auth services from path
        List<String> authServices = extractAuthServices(path);

        String query = requestUri.getRawQuery(); // may be null

        String authResponse = null;
        for (String authService : authServices) {
            MineGate.debug("Trying " + authService + "...");

            String authUrl = MineGateConfig.config.auth_urls.get(authService);
            if (authUrl == null || authUrl.isEmpty()) {
                MineGate.debug("Couldn't find " + authService + " in config");
                continue; // unknown service, skip
            }

            authResponse = fetchAuthResponse(authUrl, query);
            if (authResponse != null) {
                if(MineGateConfig.config.logConnections) {
                    MineGate.logger.info(params.get("username") + " has authenticated with " + authService);
                } else {
                    MineGate.debug("Failed authentication with " + authService);
                }
                break; // first success wins
            }
        }

        if (authResponse == null) {
            // No auth service succeeded
            if(MineGateConfig.config.logConnections) {
                MineGate.logger.info(params.get("username") + " has failed all auth services.");
            }
            exchange.sendResponseHeaders(204, -1); // No Content
            exchange.close();
            return;
        }

        byte[] bytes = authResponse.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    /**
     * Extract the request auth services and order eg;
     * localhost:3000/mojang/minehut
     * Will first check with Mojang then Minehut
     * @param path The auth service path
     * @return
     */
    private List<String> extractAuthServices(String path) {
        // Remove leading slash
        String trimmed = path.startsWith("/") ? path.substring(1) : path;

        // Remove the /session/minecraft/hasJoined suffix
        if (trimmed.endsWith(PATH_SUFFIX.substring(1))) { // suffix without leading '/'
            trimmed = trimmed.substring(0, trimmed.length() - PATH_SUFFIX.substring(1).length());
        }

        if (trimmed.isEmpty()) {
            return List.of();
        }

        return Arrays.asList(trimmed.split("/"));
    }

    /**
     * Call the auth services to see if the connection is valid
     * @param baseUrl The base URL of the service
     * @param query The query paramaters
     * @return Returns the response if any
     * @throws Exception Any invalid request throws an exception
     */
    private String fetchAuthResponse(String baseUrl, String query) {
        try {
            String targetUrl = baseUrl + (query != null && !query.isEmpty() ? "?" + query : "");

            HttpURLConnection connection = (HttpURLConnection) URI.create(targetUrl)
                    .toURL()
                    .openConnection();

            connection.setConnectTimeout(MineGateConfig.config.timeout);
            connection.setReadTimeout(MineGateConfig.config.timeout);
            connection.setRequestProperty(
                    "User-Agent",
                    MineGate.server.getVersion().getName() + "/" + MineGate.server.getVersion().getVersion()
            );
            connection.setDoInput(true);
            connection.setDoOutput(false);

            connection.connect();

            if (connection.getResponseCode() != 200) {
                return null;
            }

            try (BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) {
                    response.append(line);
                }
                return response.toString();
            }
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Split a query string into a hashmap of queries
     * @param queryString The query string
     * @return The hashmap
     */
    private HashMap<String, String> fromParams(String queryString) {
        HashMap<String, String> result = new HashMap<>();
        String[] items = queryString.replace("\\?", "").split("&");
        for(String item : items) {
            String[] query = item.split("=");
            result.put(query[0], query[1]);
        }

        return result;
    }
}
