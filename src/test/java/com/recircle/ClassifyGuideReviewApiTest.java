package com.recircle;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClassifyGuideReviewApiTest extends ApiTest {
    @Test
    void givesSampleResultsWithoutAPhoto() throws Exception {
        send(RESIDENT, "/classify", "{\"image\":null}").andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.cat").value("recyclable")).andExpect(jsonPath("$.itemKey").value("result.item"));
        send(RESIDENT, "/classify", "{\"hint\":\"unsure\"}").andExpect(jsonPath("$.confidence").value(52));
        send(RESIDENT, "/classify", "{\"hint\":\"rejected\"}").andExpect(jsonPath("$.reason").value("hazard"));
    }

    @Test
    void classifiesAPhotoWithTheBuiltInModel() throws Exception {
        var photo = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(320, 240, java.awt.image.BufferedImage.TYPE_INT_RGB), "jpeg", photo);
        String image = "data:image/jpeg;base64," + java.util.Base64.getEncoder().encodeToString(photo.toByteArray());
        send(RESIDENT, "/classify", "{\"image\":\"" + image + "\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.itemKey").doesNotExist()).andExpect(jsonPath("$.guesses", hasSize(3)))
                .andExpect(jsonPath("$.guesses[0].names.ko").isNotEmpty()).andExpect(jsonPath("$.guesses[0].cat").isNotEmpty());
        send(RESIDENT, "/classify", "{\"image\":\"" + PNG + "\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PHOTO"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Foam boxes", "Plastic bags", "Cups & straws", "Crab shells", "Coconut shells", "Greasy paper",
            "Batteries", "Diapers & masks", "vo dua", "게 껍데기"})
    void everyConfusingItemIsFound(String q) throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/guide/items").param("q", q))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void theGuideListsCommonItemsInTheRequestedLanguage() throws Exception {
        get(RESIDENT, "/guide/items?lang=ko").andExpect(jsonPath("$", hasSize(5))).andExpect(jsonPath("$[0].name").value("PET병"));
    }

    @Test
    void reviewDecisionsAreKept() throws Exception {
        get(RESIDENT, "/admin/reviews").andExpect(jsonPath("$.pending").value(3)).andExpect(jsonPath("$.accuracy").isEmpty());
        send(RESIDENT, "/admin/reviews/r2", "{\"correct\":false,\"label\":\"other\"}")
                .andExpect(jsonPath("$.pending").value(2)).andExpect(jsonPath("$.reviewed").value(1)).andExpect(jsonPath("$.accuracy").value(0));
        get(RESIDENT, "/admin/reviews").andExpect(jsonPath("$.items", hasSize(2)));
        send(RESIDENT, "/admin/reviews/r2", "{\"correct\":true}").andExpect(status().isConflict());
        send(RESIDENT, "/reviews", "{\"confidence\":52,\"photo\":\"" + PNG + "\"}").andExpect(status().isCreated());
        get(RESIDENT, "/admin/reviews").andExpect(jsonPath("$.pending").value(3)).andExpect(jsonPath("$.items[0].photo").isNotEmpty());
    }
}
