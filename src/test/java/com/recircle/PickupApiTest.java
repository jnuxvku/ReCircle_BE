package com.recircle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;

class PickupApiTest extends ApiTest {
    static final String AT_18 = "{\"time\":\"18:00\"}";
    static final String DONE = "{\"kg\":3,\"scaleUsed\":true,\"sorted\":\"partly\"}";

    static LocalDate today() {
        return LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    @Test
    void keepsTheDayTimeAndMessageTheCollectorChose() throws Exception {
        String day = today().plusDays(2).toString();
        send(COLLECTOR, "/posts/p2/reserve", "{\"date\":\"" + day + "\",\"time\":\"18:30\",\"message\":\"By motorbike\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("confirmed"))
                .andExpect(jsonPath("$.post.address").value("112 Hàm Nghi, Thanh Khê"));
        get(COLLECTOR, "/pickups").andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].date").value(day))
                .andExpect(jsonPath("$[1].time").value("18:30"))
                .andExpect(jsonPath("$[1].message").value("By motorbike"));
    }

    @Test
    void refusesDoubleReservationsAndPastDays() throws Exception {
        send(COLLECTOR, "/posts/p5/reserve", AT_18).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALREADY_RESERVED"));
        send(COLLECTOR, "/posts/p2/reserve", "{\"date\":\"" + today().minusDays(1) + "\",\"time\":\"18:00\"}")
                .andExpect(jsonPath("$.code").value("INVALID_DATE"));
        send(RESIDENT, "/posts/p2/reserve", AT_18).andExpect(status().isForbidden());
    }

    @Test
    void onlyOneOfManySimultaneousReservationsWins() throws Exception {
        try (var pool = Executors.newFixedThreadPool(8)) {
            Callable<Integer> attempt = () -> send(COLLECTOR, "/posts/p2/reserve", AT_18).andReturn().getResponse().getStatus();
            List<Integer> codes = new java.util.ArrayList<>();
            for (Future<Integer> f : pool.invokeAll(IntStream.range(0, 8).mapToObj(i -> attempt).toList())) codes.add(f.get());
            assertThat(codes).containsOnlyOnce(201).filteredOn(c -> c == 409).hasSize(7);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void theAddressStaysHiddenUntilTheGiverAccepts(boolean door) throws Exception {
        String id = createPost(door);
        send(COLLECTOR, "/posts/" + id + "/reserve", AT_18)
                .andExpect(jsonPath("$.status").value("waiting")).andExpect(jsonPath("$.post.address").doesNotExist());
        send(COLLECTOR, "/pickups/" + id + "/complete", DONE).andExpect(status().isConflict());
        send(COLLECTOR, "/pickups/" + id + "/confirm", null).andExpect(status().isForbidden());
        send(RESIDENT, "/pickups/" + id + "/confirm", null).andExpect(jsonPath("$.status").value("confirmed"));
        get(COLLECTOR, "/posts/" + id).andExpect(jsonPath("$.address").value("10 Lê Duẩn, Hải Châu")).andExpect(jsonPath("$.lat").value(16.07134));
        call(COLLECTOR, HttpMethod.DELETE, "/pickups/" + id, null).andExpect(status().isNoContent());
        get(COLLECTOR, "/posts/" + id).andExpect(jsonPath("$.address").doesNotExist()).andExpect(jsonPath("$.lat").value(16.071));
    }

    @Test
    void theGiverCanChangeTheTimeOrCancel() throws Exception {
        call(RESIDENT, HttpMethod.PATCH, "/pickups/p1", "{\"time\":\"19:00\"}").andExpect(jsonPath("$.time").value("19:00"));
        get(COLLECTOR, "/pickups").andExpect(jsonPath("$[0].time").value("19:00"));
        call(RESIDENT, HttpMethod.DELETE, "/pickups/p1", null).andExpect(status().isNoContent());
        get(COLLECTOR, "/pickups").andExpect(jsonPath("$", hasSize(0)));
        get(RESIDENT, "/posts/p1").andExpect(jsonPath("$.status").value("posted"));
        send(COLLECTOR, "/posts/p1/reserve", AT_18).andExpect(status().isCreated());
    }

    @Test
    void strangersCannotTouchAPickup() throws Exception {
        call(COLLECTOR, HttpMethod.DELETE, "/pickups/p5", null).andExpect(jsonPath("$.code").value("NOT_YOURS"));
        send(COLLECTOR, "/pickups/p5/complete", DONE).andExpect(status().isForbidden());
        get(COLLECTOR, "/posts/p5").andExpect(jsonPath("$.pickup").doesNotExist());
    }

    @Test
    void aCompletedPickupLeavesTheFeedAndCanBeThankedButNotRepeated() throws Exception {
        send(RESIDENT, "/pickups/p1/thanks", "{\"tag\":\"friendly\"}").andExpect(status().isConflict());
        send(COLLECTOR, "/pickups/p1/complete", DONE)
                .andExpect(jsonPath("$.status").value("completed")).andExpect(jsonPath("$.kg").value(3.0))
                .andExpect(jsonPath("$.scaleUsed").value(true)).andExpect(jsonPath("$.sorted").value("partly"));
        get(COLLECTOR, "/posts").andExpect(jsonPath("$[*].id", not(hasItem("p1"))));
        send(COLLECTOR, "/pickups/p1/complete", DONE).andExpect(status().isConflict());
        send(RESIDENT, "/pickups/p1/thanks", "{\"tag\":\"friendly\"}").andExpect(jsonPath("$.thanks").value("friendly"));
        get(RESIDENT, "/posts/mine").andExpect(jsonPath("$[?(@.id=='p1')].status").value("pickedUp"));
    }
}
