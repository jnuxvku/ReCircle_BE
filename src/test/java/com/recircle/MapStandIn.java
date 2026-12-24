package com.recircle;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Answers by path prefix, and remembers the last request on each. */
class MapStandIn {
    final Map<String, String> replies = new ConcurrentHashMap<>();
    final Map<String, String> seen = new ConcurrentHashMap<>();
    volatile String key;
    final String url;

    MapStandIn() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", x -> {
            String path = x.getRequestURI().getPath();
            String body = new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String at = replies.keySet().stream().filter(path::startsWith).findFirst().orElse(null);
            seen.put(at == null ? path : at, x.getRequestURI() + " " + body);
            key = x.getRequestHeaders().getFirst("Authorization");
            byte[] out = (at == null ? "{}" : replies.get(at)).getBytes(StandardCharsets.UTF_8);
            x.getResponseHeaders().add("Content-Type", "application/json");
            x.sendResponseHeaders(at == null ? 500 : 200, out.length);
            x.getResponseBody().write(out);
            x.close();
        });
        server.start();
        url = "http://127.0.0.1:" + server.getAddress().getPort();
    }
}
