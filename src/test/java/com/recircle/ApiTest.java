package com.recircle;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Drives the real API on H2, starting every test from fresh samples. */
@SpringBootTest(properties = "recircle.admin-password=" + ApiTest.ADMIN)
@AutoConfigureMockMvc
abstract class ApiTest {
    static final String RESIDENT = "resident";
    static final String COLLECTOR = "collector";
    static final String ADMIN = "team-test-only";
    static final String PNG = "data:image/png;base64,iVBORw0KGgo=";

    @Autowired
    MockMvc mvc;

    /** The device that {@link #call} acts for. */
    String key;

    String newDevice() throws Exception {
        return read(mvc.perform(post("/accounts").contentType(MediaType.APPLICATION_JSON)
                .content("{\"resident\":\"Green Turtle 27\",\"collector\":\"Red Crab 5\"}")), "$.key");
    }

    @BeforeEach
    void reset() throws Exception {
        key = newDevice();
        send(RESIDENT, "/demo/reset", null).andExpect(status().isNoContent());
        send(RESIDENT, "/demo/samples", null).andExpect(status().isNoContent());
    }

    ResultActions call(String role, HttpMethod method, String url, String body) throws Exception {
        var req = request(method, url).header("X-Role", role).header("Authorization", "Bearer " + key).header("X-Admin-Password", ADMIN);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(body);
        return mvc.perform(req);
    }

    ResultActions get(String role, String url) throws Exception {
        return call(role, HttpMethod.GET, url, null);
    }

    ResultActions send(String role, String url, String body) throws Exception {
        return call(role, HttpMethod.POST, url, body);
    }

    static <X> X read(ResultActions r, String path) throws Exception {
        return JsonPath.read(r.andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8), path);
    }

    static String newPost(String title, boolean door, String photos) {
        return """
                {"title":"%s","cat":"recyclable","material":"pet","kg":2.5,"qty":7,"windowIdx":1,"door":%s,
                 "area":"Hải Châu","address":"10 Lê Duẩn, Hải Châu","lat":16.07134,"lng":108.21567,"photos":%s}"""
                .formatted(title, door, photos);
    }

    String createPost(boolean door) throws Exception {
        return read(send(RESIDENT, "/posts", newPost("Bottles", door, "[]")), "$.id");
    }
}
