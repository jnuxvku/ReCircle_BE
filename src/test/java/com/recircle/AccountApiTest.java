package com.recircle;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class AccountApiTest extends ApiTest {
    @Test
    void everyDeviceHasItsOwnPostsAndPickups() throws Exception {
        String mine = key;
        String id = createPost(true);
        send(COLLECTOR, "/posts/" + id + "/reserve", "{\"time\":\"18:00\"}").andExpect(status().isCreated());

        key = newDevice();
        get(RESIDENT, "/posts/" + id).andExpect(jsonPath("$.owner").value("other"))
                .andExpect(jsonPath("$.address").doesNotExist()).andExpect(jsonPath("$.pickup").doesNotExist());
        get(RESIDENT, "/posts/mine").andExpect(jsonPath("$.length()").value(0));
        send(RESIDENT, "/pickups/" + id + "/confirm", null).andExpect(status().isForbidden());
        call(COLLECTOR, HttpMethod.DELETE, "/pickups/" + id, null).andExpect(jsonPath("$.code").value("NOT_YOURS"));

        key = mine;
        send(RESIDENT, "/pickups/" + id + "/confirm", null).andExpect(status().isOk());
        String accepted = key;
        key = newDevice();
        get(COLLECTOR, "/posts/" + id).andExpect(jsonPath("$.address").doesNotExist()).andExpect(jsonPath("$.lat").value(16.071));
        key = accepted;
        get(COLLECTOR, "/posts/" + id).andExpect(jsonPath("$.address").exists());
    }

    @Test
    void theRecoveryCodeWorksHoweverItIsTyped() throws Exception {
        String id = createPost(true);
        key = key.toLowerCase().replace("-", " ");
        get(RESIDENT, "/posts/mine").andExpect(jsonPath("$[0].id").value(id));
    }

    @Test
    void aNewNameShowsOnOldPosts() throws Exception {
        String id = createPost(true);
        call(RESIDENT, HttpMethod.PATCH, "/me", "{\"name\":\" 초록거북 27 \"}").andExpect(jsonPath("$.name").value("초록거북 27"));
        get(COLLECTOR, "/posts/" + id).andExpect(jsonPath("$.giver").value("초록거북 27"));
        get(COLLECTOR, "/me").andExpect(jsonPath("$.name").value("Red Crab 5"));
        call(RESIDENT, HttpMethod.PATCH, "/me", "{\"name\":\"  \"}").andExpect(status().isBadRequest());
        call(RESIDENT, HttpMethod.PATCH, "/me", "{\"name\":\"" + "x".repeat(25) + "\"}").andExpect(status().isBadRequest());
    }

    @Test
    void unknownOrMissingKeysAreRefused() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/posts").header("X-Role", RESIDENT)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("NO_ACCOUNT"));
        for (String wrong : new String[] {"00000-00000-00000-00000", "", "null"}) {
            key = wrong;
            get(RESIDENT, "/posts").andExpect(status().isUnauthorized());
        }
    }

    @Test
    void adminAndDemoNeedThePassword() throws Exception {
        for (String url : new String[] {"/demo/reset", "/demo/samples", "/admin/reviews/r2"}) {
            mvc.perform(post(url).header("Authorization", "Bearer " + key).header("X-Role", RESIDENT)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"correct\":true}"))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ADMIN_ONLY"));
        }
        mvc.perform(MockMvcRequestBuilders.get("/admin/reviews").header("X-Admin-Password", "guess")).andExpect(status().isForbidden());
        get(RESIDENT, "/posts").andExpect(jsonPath("$.length()").value(5)); // nothing was deleted
    }

    @Test
    void browsersMaySendTheKeyAndThePassword() throws Exception {
        mvc.perform(options("/admin/reviews").header("Origin", "http://localhost:5173").header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "authorization,x-role,x-admin-password")).andExpect(status().isOk());
    }
}
