package com.recircle;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The proxy to Khoa's server, against a small stand-in. */
class AiServerTest extends ApiTest {
    static volatile String reply;
    static volatile int code;

    @DynamicPropertySource
    static void ai(DynamicPropertyRegistry registry) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/classify", x -> {
            x.getRequestBody().readAllBytes();
            byte[] out = reply.getBytes(StandardCharsets.UTF_8);
            x.getResponseHeaders().add("Content-Type", "application/json");
            x.sendResponseHeaders(code, out.length);
            x.getResponseBody().write(out);
            x.close();
        });
        server.start();
        registry.add("recircle.ai-server-url", () -> "http://127.0.0.1:" + server.getAddress().getPort());
    }

    private static final String BODY = "{\"image\":\"" + PNG + "\"}";

    @Test
    void passesTheResultThrough() throws Exception {
        code = 200;
        reply = "{\"status\":\"ok\",\"cat\":\"recyclable\",\"material\":\"alu\",\"kg\":0.2,\"confidence\":88,\"item\":\"Beer can\",\"extra\":1}";
        send(RESIDENT, "/classify", BODY).andExpect(jsonPath("$.material").value("alu")).andExpect(jsonPath("$.item").value("Beer can"));
    }

    @Test
    void turnsFailuresAndNonsenseIntoOneClearError() throws Exception {
        code = 500;
        reply = "{}";
        send(RESIDENT, "/classify", BODY).andExpect(status().isBadGateway()).andExpect(jsonPath("$.code").value("AI_UNAVAILABLE"));
        code = 200;
        send(RESIDENT, "/classify", BODY).andExpect(status().isBadGateway());
        reply = "{\"status\":\"ok\",\"cat\":\"banana\"}";
        send(RESIDENT, "/classify", BODY).andExpect(status().isBadGateway());
    }
}
