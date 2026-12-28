package com.recircle;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class PostApiTest extends ApiTest {
    @Test
    void aNewPostReachesTheCollectorWithEverythingTheResidentChose() throws Exception {
        String id = createPost(false);
        get(COLLECTOR, "/posts").andExpect(jsonPath("$", hasSize(6))).andExpect(jsonPath("$[*].id", hasItem(id)));
        get(COLLECTOR, "/posts/" + id)
                .andExpect(jsonPath("$.title").value("Bottles"))
                .andExpect(jsonPath("$.windowIdx").value(1))
                .andExpect(jsonPath("$.door").value(false))
                .andExpect(jsonPath("$.owner").value("other"))
                .andExpect(jsonPath("$.status").value("posted"));
        get(RESIDENT, "/posts/mine").andExpect(jsonPath("$[0].id").value(id)).andExpect(jsonPath("$[0].owner").value("me"));
    }

    @Test
    void theGiverChoosesThePickupHours() throws Exception {
        String body = newPost("Bottles", true, "[]").replace("\"windowIdx\":1", "\"windowIdx\":0,%s");
        String id = read(send(RESIDENT, "/posts", body.formatted("\"windowFrom\":\"09:30\",\"windowTo\":\"21:00\""))
                .andExpect(status().isCreated()), "$.id");
        get(COLLECTOR, "/posts/" + id).andExpect(jsonPath("$.windowFrom").value("09:30")).andExpect(jsonPath("$.windowTo").value("21:00"));
        for (String bad : new String[] {"\"windowFrom\":\"09:30\"", "\"windowFrom\":\"21:00\",\"windowTo\":\"09:30\"", "\"windowFrom\":\"09:30\",\"windowTo\":\"09:30\""}) {
            send(RESIDENT, "/posts", body.formatted(bad)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_WINDOW"));
        }
        get(COLLECTOR, "/posts/p2").andExpect(jsonPath("$.windowFrom").doesNotExist());
    }

    @Test
    void aTitleFromTheAiComesInEveryLanguage() throws Exception {
        String body = """
                {"title":"%s","cat":"recyclable","material":"other","kg":0.1,"qty":1,"windowIdx":0,"door":true,
                 "area":"Hải Châu","address":"10 Lê Duẩn","lat":16.07,"lng":108.22,"photos":[]}""";
        send(RESIDENT, "/posts", body.formatted("플라스틱 제품")).andExpect(status().isCreated());
        get(COLLECTOR, "/posts").andExpect(jsonPath("$[0].title").value("플라스틱 제품"))
                .andExpect(jsonPath("$[0].titleNames.vi").value("Đồ nhựa")).andExpect(jsonPath("$[0].titleNames.en").value("Plastic item"));
        send(RESIDENT, "/posts", body.formatted("우리집 플라스틱 제품")).andExpect(status().isCreated());
        get(COLLECTOR, "/posts").andExpect(jsonPath("$[0].titleNames").doesNotExist());
    }

    @Test
    void onlyTheGiverSeesTheExactAddressBeforeAReservation() throws Exception {
        String id = createPost(true);
        get(RESIDENT, "/posts/" + id).andExpect(jsonPath("$.address").value("10 Lê Duẩn, Hải Châu")).andExpect(jsonPath("$.lat").value(16.07134));
        get(COLLECTOR, "/posts/" + id).andExpect(jsonPath("$.address").doesNotExist()).andExpect(jsonPath("$.lat").value(16.071));
    }

    @Test
    void radiusFiltersTheFeed() throws Exception {
        get(COLLECTOR, "/posts?radius=1000").andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void savingTwiceCountsOnce() throws Exception {
        send(COLLECTOR, "/posts/p2/favorite", null).andExpect(jsonPath("$.saves").value(1)).andExpect(jsonPath("$.saved").value(true));
        send(COLLECTOR, "/posts/p2/favorite", null).andExpect(jsonPath("$.saves").value(1));
        get(RESIDENT, "/posts/p2").andExpect(jsonPath("$.saved").value(false));
        call(COLLECTOR, HttpMethod.DELETE, "/posts/p2/favorite", null).andExpect(jsonPath("$.saves").value(0));
    }

    @Test
    void servesUploadedPhotos() throws Exception {
        var created = send(RESIDENT, "/posts", newPost("With photo", true, "[\"" + PNG + "\"]")).andExpect(status().isCreated());
        String url = read(created, "$.photos[0]");
        mvc.perform(MockMvcRequestBuilders.get(url)).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
    }

    @Test
    void rejectsBadInput() throws Exception {
        send(RESIDENT, "/posts", newPost(" ", true, "[]")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        send(RESIDENT, "/posts", newPost("x", true, "[\"data:image/svg+xml;base64,PHN2Zz4=\"]")).andExpect(jsonPath("$.code").value("INVALID_PHOTO"));
        send(RESIDENT, "/posts", "{\"cat\":\"nope\"}").andExpect(status().isBadRequest());
        send(RESIDENT, "/posts", newPost("x", true, "[]").replace("recyclable", "hazard")).andExpect(jsonPath("$.code").value("NOT_FOR_PICKUP"));
        send(COLLECTOR, "/posts", newPost("x", true, "[]")).andExpect(status().isForbidden());
        get(RESIDENT, "/posts/none").andExpect(status().isNotFound());
        get("admin", "/posts").andExpect(status().isBadRequest());
    }

    @Test
    void allowsTheFrontendOriginOnly() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/posts").header("Origin", "https://jnuxvku.github.io"))
                .andExpect(header().string("Access-Control-Allow-Origin", "https://jnuxvku.github.io"));
        mvc.perform(MockMvcRequestBuilders.get("/posts").header("Origin", "https://evil.example")).andExpect(status().isForbidden());
    }
}
