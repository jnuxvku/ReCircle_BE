package com.recircle;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Without a key: Photon and OSRM. Replies are shortened copies of real ones. */
class PublicMapsTest extends ApiTest {
    static MapStandIn server;
    static final String FOUR = "{\"points\":[[16.061,108.203],[16.07,108.23],[16.065,108.21],[16.071,108.222]],\"optimize\":true}";

    @DynamicPropertySource
    static void maps(DynamicPropertyRegistry registry) throws Exception {
        server = new MapStandIn();
        registry.add("recircle.maps.ors-key", () -> "");
        registry.add("recircle.maps.photon-url", () -> server.url);
        registry.add("recircle.maps.osrm-url", () -> server.url);
    }

    @BeforeEach
    void replies() {
        server.replies.clear();
        server.replies.put("/api/", """
                {"features":[
                 {"properties":{"housenumber":"24","street":"Đường Lê Duẩn","district":"Hải Châu","city":"Đà Nẵng"},"geometry":{"coordinates":[108.2219,16.0716]}},
                 {"properties":{"housenumber":"24","street":"Đường Lê Duẩn","district":"Hải Châu"},"geometry":{"coordinates":[108.2220,16.0717]}},
                 {"properties":{"name":"Far away","city":"Huế"},"geometry":{"coordinates":[107.58,16.46]}}]}""");
        server.replies.put("/trip/", """
                {"waypoints":[{"waypoint_index":0},{"waypoint_index":2},{"waypoint_index":1},{"waypoint_index":3}]}""");
        server.replies.put("/route/", """
                {"routes":[{"distance":4321,"duration":601,"geometry":{"coordinates":[[108.203,16.061],[108.222,16.071]]}}]}""");
    }

    @Test
    void findsPlacesInDaNangOnly() throws Exception {
        get(RESIDENT, "/places?q=le duan").andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].name").value("24 Đường Lê Duẩn"))
                .andExpect(jsonPath("$[0].area").value("Hải Châu")).andExpect(jsonPath("$[0].lat").value(16.0716));
        get(RESIDENT, "/places?q=a").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void ordersStopsAndFollowsRoads() throws Exception {
        send(COLLECTOR, "/route", FOUR).andExpect(jsonPath("$.order", contains(0, 2, 1, 3))).andExpect(jsonPath("$.km").value(4.3))
                .andExpect(jsonPath("$.min").value(11)).andExpect(jsonPath("$.line[0]", contains(16.061, 108.203)));
        // the road route is asked for in the new order
        org.assertj.core.api.Assertions.assertThat(server.seen.get("/route/")).contains("108.203,16.061;108.21,16.065;108.23,16.07;108.222,16.071");
    }

    @Test
    void refusesPointsElsewhereAndReportsFailures() throws Exception {
        send(COLLECTOR, "/route", "{\"points\":[[37.5,127.0],[16.07,108.23]]}").andExpect(status().isBadRequest());
        send(COLLECTOR, "/route", "{\"points\":[[16.07,108.23]]}").andExpect(status().isBadRequest());
        server.replies.clear();
        get(RESIDENT, "/places?q=le duan").andExpect(status().isBadGateway()).andExpect(jsonPath("$.code").value("MAP_UNAVAILABLE"));
        send(COLLECTOR, "/route", FOUR).andExpect(status().isBadGateway());
    }
}
