package com.recircle;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The app holds nothing that nobody entered. */
class EmptyStartTest extends ApiTest {
    @Override
    @BeforeEach
    void reset() throws Exception {
        key = newDevice();
        send(RESIDENT, "/demo/reset", null).andExpect(status().isNoContent());
    }

    @Test
    void everythingStartsAtZero() throws Exception {
        for (String role : List.of(RESIDENT, COLLECTOR)) {
            get(role, "/posts").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
            get(role, "/impact").andExpect(jsonPath("$.co2").value(0.0)).andExpect(jsonPath("$.items").value(0))
                    .andExpect(jsonPath("$.kg").value(0.0)).andExpect(jsonPath("$.points").value(0))
                    .andExpect(jsonPath("$.weekly", contains(0.0, 0.0, 0.0, 0.0, 0.0, 0.0)))
                    .andExpect(jsonPath("$.byMaterial.cardboard").value(0.0));
        }
        get(COLLECTOR, "/pickups").andExpect(jsonPath("$", hasSize(0)));
        get(RESIDENT, "/admin/reviews").andExpect(jsonPath("$.pending").value(0)).andExpect(jsonPath("$.reviewed").value(0))
                .andExpect(jsonPath("$.accuracy").isEmpty()).andExpect(jsonPath("$.items", hasSize(0)));
    }

    @Test
    void countsComeFromWhatPeopleDid() throws Exception {
        String first = createPost(true);
        String second = createPost(true);
        get(COLLECTOR, "/posts/" + first).andExpect(jsonPath("$.giverShares").value(2)).andExpect(jsonPath("$.saves").value(0));
        send(COLLECTOR, "/posts/" + first + "/reserve", "{\"time\":\"18:00\"}").andExpect(jsonPath("$.collectorPickups").value(0));
        send(RESIDENT, "/pickups/" + first + "/confirm", null);
        send(COLLECTOR, "/pickups/" + first + "/complete", "{\"kg\":2,\"sorted\":\"yes\"}").andExpect(jsonPath("$.collectorPickups").value(1));
        send(COLLECTOR, "/posts/" + second + "/reserve", "{\"time\":\"18:00\"}").andExpect(status().isCreated());
        get(RESIDENT, "/posts/" + second).andExpect(jsonPath("$.pickup.collectorPickups").value(1));
    }

    @Test
    void addingSamplesKeepsRealPostsAndWorksOnce() throws Exception {
        String mine = createPost(true);
        for (int i = 0; i < 2; i++) {
            send(RESIDENT, "/demo/samples", null).andExpect(status().isNoContent());
            get(RESIDENT, "/posts").andExpect(jsonPath("$", hasSize(6))).andExpect(jsonPath("$[0].id").value(mine));
        }
        send(RESIDENT, "/demo/reset", null);
        get(RESIDENT, "/posts").andExpect(jsonPath("$", hasSize(0)));
        get(RESIDENT, "/me").andExpect(jsonPath("$.name").value("Green Turtle 27")); // accounts stay
    }
}
