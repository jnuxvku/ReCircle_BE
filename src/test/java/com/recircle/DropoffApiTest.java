package com.recircle;

import static org.hamcrest.Matchers.contains;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.recircle.common.Numbers;
import java.util.List;
import org.junit.jupiter.api.Test;

class DropoffApiTest extends ApiTest {
    private void pickUp(String id, double kg) throws Exception {
        send(COLLECTOR, "/pickups/" + id + "/complete", "{\"kg\":" + kg + ",\"sorted\":\"yes\"}").andExpect(status().isOk());
    }

    private void reserve(String id) throws Exception {
        send(COLLECTOR, "/posts/" + id + "/reserve", "{\"time\":\"18:00\"}").andExpect(status().isCreated());
    }

    @Test
    void splitsTheScaleWeightAndRecyclesThePosts() throws Exception {
        reserve("p2");
        pickUp("p1", 1);
        pickUp("p2", 3);
        send(COLLECTOR, "/dropoffs", "{\"scaleKg\":4.4,\"postIds\":[\"p1\",\"p2\"]}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[?(@.postId=='p1')].finalKg").value(1.1))
                .andExpect(jsonPath("$.items[?(@.postId=='p2')].finalKg").value(3.3))
                .andExpect(jsonPath("$.co2").value(5.94)); // 1.1 x 1.5 + 3.3 x 1.3
        get(RESIDENT, "/posts/p1").andExpect(jsonPath("$.status").value("recycled"));
    }

    @Test
    void confirmedImpactStaysTheSameWhenNewPickupsStart() throws Exception {
        get(COLLECTOR, "/impact").andExpect(jsonPath("$.co2").value(0.0)).andExpect(jsonPath("$.confirmed").value(false));
        pickUp("p1", 2);
        get(COLLECTOR, "/impact").andExpect(jsonPath("$.co2").value(0.0));
        send(COLLECTOR, "/dropoffs", "{\"scaleKg\":2,\"postIds\":[\"p1\"]}").andExpect(status().isCreated());
        for (String role : List.of(RESIDENT, COLLECTOR)) {
            get(role, "/impact").andExpect(jsonPath("$.co2").value(3.0)).andExpect(jsonPath("$.items").value(1))
                    .andExpect(jsonPath("$.points").value(12)).andExpect(jsonPath("$.confirmed").value(true))
                    .andExpect(jsonPath("$.byMaterial.pet").value(2.0)).andExpect(jsonPath("$.weekly", contains(0.0, 0.0, 0.0, 0.0, 0.0, 2.0)));
        }
        reserve("p3");
        pickUp("p3", 5);
        get(COLLECTOR, "/impact").andExpect(jsonPath("$.co2").value(3.0)).andExpect(jsonPath("$.confirmed").value(false));
    }

    @Test
    void refusesLoadsThatAreNotReadyNotYoursOrAlreadyDroppedOff() throws Exception {
        send(COLLECTOR, "/dropoffs", "{\"scaleKg\":1,\"postIds\":[\"p1\"]}").andExpect(jsonPath("$.code").value("NOT_PICKED_UP"));
        send(COLLECTOR, "/dropoffs", "{\"scaleKg\":1,\"postIds\":[\"p5\"]}").andExpect(jsonPath("$.code").value("NOT_YOURS"));
        send(COLLECTOR, "/dropoffs", "{\"scaleKg\":0,\"postIds\":[\"p1\"]}").andExpect(status().isBadRequest());
        send(COLLECTOR, "/dropoffs", "{\"scaleKg\":1,\"postIds\":[]}").andExpect(status().isBadRequest());
        pickUp("p1", 1);
        String once = "{\"scaleKg\":1,\"postIds\":[\"p1\",\"p1\"]}";
        send(COLLECTOR, "/dropoffs", once).andExpect(status().isCreated()).andExpect(jsonPath("$.items.length()").value(1));
        send(COLLECTOR, "/dropoffs", once).andExpect(status().isConflict());
    }

    @Test
    void splitMatchesTheFrontendRule() {
        assertThat(Numbers.splitByEstimate(9.2, List.of(0.4, 3.2, 5.0))).containsExactly(0.43, 3.42, 5.35);
        assertThat(Numbers.splitByEstimate(2, List.of(0.0))).containsExactly(0.0);
    }
}
