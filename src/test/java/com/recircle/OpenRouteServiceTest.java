package com.recircle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** With a key: openrouteservice, against a stand-in that follows its documentation. */
class OpenRouteServiceTest extends ApiTest {
    static MapStandIn server;

    @DynamicPropertySource
    static void maps(DynamicPropertyRegistry registry) throws Exception {
        server = new MapStandIn();
        registry.add("recircle.maps.ors-key", () -> "test-key");
        registry.add("recircle.maps.ors-url", () -> server.url);
        registry.add("recircle.maps.photon-url", () -> server.url);
    }

    @Test
    void searchesPhotonFirstAndItselfWhenThatIsDown() throws Exception {
        server.replies.put("/api/", """
                {"features":[{"properties":{"name":"Đường Lê Duẩn","district":"Hải Châu"},"geometry":{"coordinates":[108.2219,16.0716]}}]}""");
        get(RESIDENT, "/places?q=le duan").andExpect(jsonPath("$[0].area").value("Hải Châu"));
        server.replies.remove("/api/");
        server.replies.put("/pelias/v1/autocomplete", """
                {"features":[{"properties":{"name":"24 Lê Duẩn","county":"Thanh Khe"},"geometry":{"coordinates":[108.2219,16.0716]}}]}""");
        get(RESIDENT, "/places?q=le duan").andExpect(jsonPath("$[0].name").value("24 Lê Duẩn")).andExpect(jsonPath("$[0].area").value("Đà Nẵng"));
        assertThat(server.key).isEqualTo("test-key");
    }

    @Test
    void ordersStopsAndFollowsRoads() throws Exception {
        server.replies.put("/vroom/v0", """
                {"routes":[{"steps":[{"type":"start"},{"type":"job","id":2},{"type":"job","id":1},{"type":"end"}]}]}""");
        server.replies.put("/openrouteservice/v2/directions/", """
                {"features":[{"properties":{"summary":{"distance":4321,"duration":601}},"geometry":{"coordinates":[[108.203,16.061],[108.222,16.071]]}}]}""");
        send(COLLECTOR, "/route", PublicMapsTest.FOUR).andExpect(jsonPath("$.order", contains(0, 2, 1, 3))).andExpect(jsonPath("$.min").value(11));
        assertThat(server.seen.get("/openrouteservice/v2/directions/")).contains("[[108.203,16.061],[108.21,16.065],[108.23,16.07],[108.222,16.071]]");
        // a stop the optimizer left out is an error, not a silently shorter route
        server.replies.put("/vroom/v0", "{\"routes\":[{\"steps\":[{\"type\":\"job\",\"id\":2}]}]}");
        send(COLLECTOR, "/route", PublicMapsTest.FOUR).andExpect(status().isBadGateway());
    }
}
